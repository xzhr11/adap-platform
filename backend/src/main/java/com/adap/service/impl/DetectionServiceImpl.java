package com.adap.service.impl;

import com.adap.common.BizException;
import com.adap.common.DateUtil;
import com.adap.common.LoginUser;
import com.adap.common.PageResult;
import com.adap.dto.AlertMessage;
import com.adap.dto.DetectResult;
import com.adap.dto.TaskDetailVO;
import com.adap.dto.TaskQuery;
import com.adap.entity.DetectionObject;
import com.adap.entity.DetectionTask;
import com.adap.entity.Vehicle;
import com.adap.entity.WarningRecord;
import com.adap.mapper.DetectionObjectMapper;
import com.adap.mapper.DetectionTaskMapper;
import com.adap.mapper.VehicleMapper;
import com.adap.mapper.WarningMapper;
import com.adap.service.DetectClient;
import com.adap.service.DetectionService;
import com.adap.service.RiskEngine;
import com.adap.ws.AlertWebSocketHandler;
import com.adap.config.AppProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 检测业务流程：
 * 1. 校验并保存图片 → 2. 创建任务（PENDING） → 3. 调用 YOLO 服务
 * 4. 目标逐个做距离与风险分级 → 5. 写目标明细 → 6. 规则生成预警 → 7. 回写任务结果
 */
@Slf4j
@Service
public class DetectionServiceImpl implements DetectionService {

    private static final List<String> ALLOWED_EXT = List.of("jpg", "jpeg", "png", "webp", "bmp");
    private static final long MAX_SIZE = 10L * 1024 * 1024;
    private static final int MAX_WARNING_PER_TASK = 6;

    private final DetectionTaskMapper taskMapper;
    private final DetectionObjectMapper objectMapper;
    private final WarningMapper warningMapper;
    private final VehicleMapper vehicleMapper;
    private final DetectClient detectClient;
    private final RiskEngine riskEngine;
    private final AppProperties properties;
    private final AlertWebSocketHandler alertHandler;

    public DetectionServiceImpl(DetectionTaskMapper taskMapper,
                                DetectionObjectMapper objectMapper,
                                WarningMapper warningMapper,
                                VehicleMapper vehicleMapper,
                                DetectClient detectClient,
                                RiskEngine riskEngine,
                                AppProperties properties,
                                AlertWebSocketHandler alertHandler) {
        this.taskMapper = taskMapper;
        this.objectMapper = objectMapper;
        this.warningMapper = warningMapper;
        this.vehicleMapper = vehicleMapper;
        this.detectClient = detectClient;
        this.riskEngine = riskEngine;
        this.properties = properties;
        this.alertHandler = alertHandler;
    }

    @Override
    public TaskDetailVO detect(MultipartFile file, Long vehicleId, Double ownSpeedKmh) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择需要检测的图片");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BizException("图片不能超过 10MB");
        }
        String original = file.getOriginalFilename() == null ? "upload.jpg" : file.getOriginalFilename();
        String ext = original.contains(".")
                ? original.substring(original.lastIndexOf('.') + 1).toLowerCase()
                : "";
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException("仅支持 jpg / png / webp / bmp 格式图片");
        }

        LoginUser user = com.adap.common.UserContext.require();
        String dayDir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path dir = Paths.get(properties.getUploadDir(), dayDir).toAbsolutePath();
        Path target = dir.resolve(fileName);
        byte[] bytes;
        try {
            Files.createDirectories(dir);
            bytes = file.getBytes();
            Files.write(target, bytes);
        } catch (IOException e) {
            log.error("图片保存失败", e);
            throw new BizException(500, "图片保存失败，请检查上传目录权限");
        }

        DetectionTask task = new DetectionTask();
        task.setUserId(user.getId());
        task.setVehicleId(vehicleId);
        task.setSourceName(original);
        task.setImagePath(dayDir + "/" + fileName);
        task.setOwnSpeed(BigDecimal.valueOf(ownSpeedKmh == null ? 0 : ownSpeedKmh));
        task.setStatus("PENDING");
        taskMapper.insert(task);

        // 任务关联车辆时，把车牌一并写入预警记录，便于按车辆追踪
        String plateNo = null;
        if (vehicleId != null) {
            Vehicle vehicle = vehicleMapper.findById(vehicleId);
            plateNo = vehicle == null ? null : vehicle.getPlateNo();
        }

        long begin = System.currentTimeMillis();
        DetectResult result;
        try {
            taskMapper.updateStatus(task.getId(), "RUNNING", null);
            result = detectClient.detect(bytes, original);
        } catch (Exception e) {
            log.error("调用检测服务失败, taskId={}", task.getId(), e);
            taskMapper.updateStatus(task.getId(), "FAILED", "检测服务调用失败：" + e.getMessage());
            throw new BizException(500, "检测服务未启动或调用失败，请先启动 detect-service");
        }
        if (result == null) {
            taskMapper.updateStatus(task.getId(), "FAILED", "检测服务返回空结果");
            throw new BizException(500, "检测服务返回空结果");
        }

        int width = result.getWidth() == null ? 0 : result.getWidth();
        int height = result.getHeight() == null ? 0 : result.getHeight();
        double speed = task.getOwnSpeed().doubleValue();

        List<DetectionObject> objects = new ArrayList<>();
        // 同类同等级的预警只保留最紧急的一条，避免同一帧里重复刷屏
        Map<String, WarningRecord> warningPool = new LinkedHashMap<>();
        String maxLevel = null;
        BigDecimal maxScore = BigDecimal.ZERO;

        List<DetectResult.Item> items = result.getObjects() == null ? Collections.emptyList() : result.getObjects();
        for (DetectResult.Item item : items) {
            if (item.getBbox() == null || item.getBbox().size() < 4) {
                continue;
            }
            int x = item.getBbox().get(0).intValue();
            int y = item.getBbox().get(1).intValue();
            int w = item.getBbox().get(2).intValue();
            int h = item.getBbox().get(3).intValue();
            double confidence = item.getConfidence() == null ? 0 : item.getConfidence();

            RiskEngine.Assessment assessment =
                    riskEngine.assess(item.getLabel(), confidence, y, h, width, height, speed);

            DetectionObject obj = new DetectionObject();
            obj.setTaskId(task.getId());
            obj.setLabel(item.getLabel());
            obj.setLabelCn(item.getLabelCn() == null ? RiskEngine.toChinese(item.getLabel()) : item.getLabelCn());
            obj.setClassId(item.getClassId());
            obj.setConfidence(BigDecimal.valueOf(confidence).setScale(4, BigDecimal.ROUND_HALF_UP));
            obj.setBboxX(x);
            obj.setBboxY(y);
            obj.setBboxW(w);
            obj.setBboxH(h);
            obj.setDistanceM(assessment.getDistanceM());
            obj.setRiskLevel(assessment.getLevel());
            obj.setRiskScore(assessment.getScore());
            objects.add(obj);

            if (RiskEngine.rank(assessment.getLevel()) > RiskEngine.rank(maxLevel)) {
                maxLevel = assessment.getLevel();
            }
            if (assessment.getScore().compareTo(maxScore) > 0) {
                maxScore = assessment.getScore();
            }

            WarningRecord warning = buildWarning(task, obj, assessment, plateNo);
            if (warning != null) {
                // 同一类别 + 同一等级只保留距离最近的一条
                String key = obj.getLabel() + "#" + warning.getLevel();
                WarningRecord exist = warningPool.get(key);
                if (exist == null || closerThan(obj, exist)) {
                    warningPool.put(key, warning);
                }
            }
        }

        List<WarningRecord> warnings = new ArrayList<>(warningPool.values());
        warnings.sort((a, b) -> {
            int rank = RiskEngine.rank(b.getLevel()) - RiskEngine.rank(a.getLevel());
            if (rank != 0) {
                return rank;
            }
            return Double.compare(a.getDistanceM() == null ? 999 : a.getDistanceM().doubleValue(),
                    b.getDistanceM() == null ? 999 : b.getDistanceM().doubleValue());
        });
        if (warnings.size() > MAX_WARNING_PER_TASK) {
            warnings = new ArrayList<>(warnings.subList(0, MAX_WARNING_PER_TASK));
        }

        // 复杂场景：多个中高风险目标同时出现
        long dangerous = objects.stream()
                .filter(o -> RiskEngine.rank(o.getRiskLevel()) >= 2)
                .count();
        if (dangerous >= 3 && warnings.size() < MAX_WARNING_PER_TASK) {
            WarningRecord dense = new WarningRecord();
            dense.setTaskId(task.getId());
            dense.setVehicleId(task.getVehicleId());
            dense.setPlateNo(plateNo);
            dense.setWarnType("DENSE_SCENE");
            dense.setLevel(RiskEngine.MEDIUM);
            dense.setTitle("多目标聚集");
            dense.setDetail("本帧同时出现 " + dangerous + " 个中高风险目标，建议减速并加强观察");
            dense.setObjectLabel("多目标");
            dense.setCreateTime(LocalDateTime.now());
            warnings.add(dense);
        }

        if (!objects.isEmpty()) {
            objectMapper.batchInsert(objects);
        }
        if (!warnings.isEmpty()) {
            warningMapper.batchInsert(warnings);
        }

        int cost = result.getElapsedMs() != null
                ? result.getElapsedMs()
                : (int) (System.currentTimeMillis() - begin);
        task.setImageWidth(width);
        task.setImageHeight(height);
        task.setStatus("DONE");
        task.setObjectCount(objects.size());
        task.setRiskLevel(maxLevel);
        task.setMaxScore(maxScore);
        task.setCostMs(cost);
        taskMapper.updateResult(task);

        // 实时推送：把本次最紧急的几条预警推给在线页面（管理员全收，操作员只收自己的任务）
        if (!warnings.isEmpty()) {
            int pushCount = Math.min(3, warnings.size());
            for (int i = 0; i < pushCount; i++) {
                WarningRecord item = warnings.get(i);
                alertHandler.push(AlertMessage.of(item, task.getId(), plateNo), user.getId());
            }
        }

        TaskDetailVO vo = new TaskDetailVO();
        task.setCreateTime(LocalDateTime.now());
        vo.setTask(task);
        vo.setObjects(objects);
        vo.setWarnings(warnings);
        return vo;
    }

    /**
     * 同类预警比较：距离更近者优先保留
     */
    private boolean closerThan(DetectionObject obj, WarningRecord exist) {
        if (exist.getDistanceM() == null) {
            return obj.getDistanceM() != null;
        }
        if (obj.getDistanceM() == null) {
            return false;
        }
        return obj.getDistanceM().compareTo(exist.getDistanceM()) < 0;
    }

    /**
     * 根据目标风险生成预警记录
     */
    private WarningRecord buildWarning(DetectionTask task, DetectionObject obj,
                                       RiskEngine.Assessment assessment, String plateNo) {
        String level = assessment.getLevel();
        if (level == null) {
            return null;
        }
        String type;
        String title;
        if ("person".equals(obj.getLabel()) || "bicycle".equals(obj.getLabel()) || "motorcycle".equals(obj.getLabel())) {
            type = "VULNERABLE_USER";
            title = "弱势交通参与者接近：" + obj.getLabelCn();
        } else if ("car".equals(obj.getLabel()) || "bus".equals(obj.getLabel()) || "truck".equals(obj.getLabel())) {
            type = "SAFE_DISTANCE";
            title = "前方车辆距离不足：" + obj.getLabelCn();
        } else if ("traffic light".equals(obj.getLabel()) || "stop sign".equals(obj.getLabel())) {
            type = "SIGNAL_AHEAD";
            title = "前方交通设施提醒：" + obj.getLabelCn();
        } else {
            type = "OTHER";
            title = "前方目标提醒";
        }
        // 仅信号灯类保留低风险提示，其余仅记录中高风险，避免预警刷屏
        if (RiskEngine.LOW.equals(level) && !"SIGNAL_AHEAD".equals(type)) {
            return null;
        }

        WarningRecord warning = new WarningRecord();
        warning.setTaskId(task.getId());
        warning.setVehicleId(task.getVehicleId());
        warning.setPlateNo(plateNo);
        warning.setWarnType(type);
        warning.setLevel(level);
        warning.setTitle(title);
        warning.setDetail(assessment.getReason());
        warning.setObjectLabel(obj.getLabelCn());
        warning.setConfidence(obj.getConfidence());
        warning.setDistanceM(obj.getDistanceM());
        warning.setCreateTime(LocalDateTime.now());
        return warning;
    }

    @Override
    public PageResult<DetectionTask> page(TaskQuery query, LoginUser user) {
        // 普通操作员只能查看自己提交的任务
        if (!user.isAdmin()) {
            query.setOnlyUserId(user.getId());
        }
        query.setStartDate(DateUtil.startOfDay(query.getStartDate()));
        query.setEndDate(DateUtil.endOfDay(query.getEndDate()));
        long total = taskMapper.count(query);
        List<DetectionTask> list = total == 0 ? Collections.emptyList() : taskMapper.page(query);
        return PageResult.of(total, list);
    }

    @Override
    public TaskDetailVO detail(Long taskId, LoginUser user) {
        DetectionTask task = taskMapper.findById(taskId);
        if (task == null) {
            throw new BizException(404, "检测任务不存在");
        }
        if (!user.isAdmin() && !task.getUserId().equals(user.getId())) {
            throw new BizException(403, "无权查看他人任务");
        }
        TaskDetailVO vo = new TaskDetailVO();
        vo.setTask(task);
        vo.setObjects(objectMapper.listByTask(taskId));
        vo.setWarnings(warningMapper.listByTask(taskId));
        return vo;
    }

    @Override
    public Map<String, Object> serviceHealth() {
        Map<String, Object> health = detectClient.health();
        Map<String, Object> data = new HashMap<>();
        data.put("available", health != null);
        if (health != null) {
            data.put("model", health.get("model"));
            data.put("device", health.get("device"));
        }
        return data;
    }
}
