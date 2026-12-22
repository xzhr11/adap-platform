package com.adap.service.impl;

import com.adap.common.BizException;
import com.adap.common.DateUtil;
import com.adap.common.LoginUser;
import com.adap.common.PageResult;
import com.adap.dto.AlertMessage;
import com.adap.dto.DetectResult;
import com.adap.dto.TaskDetailVO;
import com.adap.dto.TaskQuery;
import com.adap.dto.VideoDetectResult;
import com.adap.entity.DetectionFrame;
import com.adap.entity.DetectionObject;
import com.adap.entity.DetectionTask;
import com.adap.entity.Vehicle;
import com.adap.entity.WarningRecord;
import com.adap.mapper.DetectionFrameMapper;
import com.adap.mapper.DetectionObjectMapper;
import com.adap.mapper.DetectionTaskMapper;
import com.adap.mapper.VehicleMapper;
import com.adap.mapper.WarningMapper;
import com.adap.service.DetectClient;
import com.adap.service.DetectionService;
import com.adap.service.RiskEngine;
import com.adap.ws.AlertWebSocketHandler;
import com.adap.config.AppProperties;
import lombok.Data;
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
import java.util.Base64;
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

    /** 视频抽帧检测：允许的容器格式、体积上限、默认抽帧参数 */
    private static final List<String> ALLOWED_VIDEO_EXT =
            List.of("mp4", "mov", "avi", "mkv", "webm", "flv", "m4v");
    private static final long MAX_VIDEO_SIZE = 200L * 1024 * 1024;
    private static final int VIDEO_MAX_FRAMES = 12;
    private static final int VIDEO_DEFAULT_FRAMES = 8;
    private static final double VIDEO_DEFAULT_INTERVAL = 1.0;

    private final DetectionTaskMapper taskMapper;
    private final DetectionObjectMapper objectMapper;
    private final DetectionFrameMapper frameMapper;
    private final WarningMapper warningMapper;
    private final VehicleMapper vehicleMapper;
    private final DetectClient detectClient;
    private final RiskEngine riskEngine;
    private final AppProperties properties;
    private final AlertWebSocketHandler alertHandler;

    public DetectionServiceImpl(DetectionTaskMapper taskMapper,
                                DetectionObjectMapper objectMapper,
                                DetectionFrameMapper frameMapper,
                                WarningMapper warningMapper,
                                VehicleMapper vehicleMapper,
                                DetectClient detectClient,
                                RiskEngine riskEngine,
                                AppProperties properties,
                                AlertWebSocketHandler alertHandler) {
        this.taskMapper = taskMapper;
        this.objectMapper = objectMapper;
        this.frameMapper = frameMapper;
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
        task.setMediaType("IMAGE");
        task.setFrameCount(1);
        task.setDurationMs(0);
        task.setWorstTimeMs(0);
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

        // 单帧的“目标 -> 距离 -> 分级 -> 预警”全部交给同一个方法，视频逐帧复用它
        FrameOutcome outcome = processFrame(task, result.getObjects(), width, height, speed, plateNo);
        List<DetectionObject> objects = outcome.getObjects();
        List<WarningRecord> warnings = outcome.getWarnings();
        String maxLevel = outcome.getLevel();
        BigDecimal maxScore = outcome.getScore();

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
        task.setMediaType("IMAGE");
        task.setFrameCount(1);
        task.setDurationMs(0);
        task.setWorstTimeMs(0);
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
     * 单帧处理：目标 -> 估算距离 -> 风险分级 -> 生成预警（同类别同等级只留最近的一条）。
     * 单图检测与视频的每一抽样帧都走这一条链路，保证判定口径一致。
     */
    private FrameOutcome processFrame(DetectionTask task, List<DetectResult.Item> items,
                                      int width, int height, double speed, String plateNo) {
        FrameOutcome outcome = new FrameOutcome();
        List<DetectionObject> objects = new ArrayList<>();
        // 同类同等级的预警只保留最紧急的一条，避免同一帧里重复刷屏
        Map<String, WarningRecord> warningPool = new LinkedHashMap<>();
        String maxLevel = null;
        BigDecimal maxScore = BigDecimal.ZERO;

        List<DetectResult.Item> safeItems = items == null ? Collections.emptyList() : items;
        for (DetectResult.Item item : safeItems) {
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

        outcome.setObjects(objects);
        outcome.setWarnings(warnings);
        outcome.setLevel(maxLevel);
        outcome.setScore(maxScore);
        return outcome;
    }

    /**
     * 视频抽帧检测：
     * 1. 视频落盘并建任务 → 2. 交给检测服务按间隔抽帧推理
     * 3. 逐帧复用 processFrame 判定风险，形成时间轴 → 4. 取风险最高的一帧作为画面快照与目标明细
     */
    @Override
    public TaskDetailVO detectVideo(MultipartFile file, Long vehicleId, Double ownSpeedKmh,
                                    Integer maxFrames, Double intervalSec) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择需要检测的车载视频");
        }
        if (file.getSize() > MAX_VIDEO_SIZE) {
            throw new BizException("视频不能超过 200MB");
        }
        String original = file.getOriginalFilename() == null ? "upload.mp4" : file.getOriginalFilename();
        String ext = original.contains(".")
                ? original.substring(original.lastIndexOf('.') + 1).toLowerCase()
                : "";
        if (!ALLOWED_VIDEO_EXT.contains(ext)) {
            throw new BizException("仅支持 mp4 / mov / avi / mkv / webm / flv 格式视频");
        }

        int frameLimit = (maxFrames == null || maxFrames < 2)
                ? VIDEO_DEFAULT_FRAMES
                : Math.min(maxFrames, VIDEO_MAX_FRAMES);
        double interval = (intervalSec == null || intervalSec < 0.2)
                ? VIDEO_DEFAULT_INTERVAL
                : Math.min(intervalSec, 10.0);

        LoginUser user = com.adap.common.UserContext.require();
        String dayDir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path dir = Paths.get(properties.getUploadDir(), dayDir).toAbsolutePath();
        byte[] bytes;
        try {
            Files.createDirectories(dir);
            bytes = file.getBytes();
            Files.write(dir.resolve(fileName), bytes);
        } catch (IOException e) {
            log.error("视频保存失败", e);
            throw new BizException(500, "视频保存失败，请检查上传目录权限");
        }

        DetectionTask task = new DetectionTask();
        task.setUserId(user.getId());
        task.setVehicleId(vehicleId);
        task.setSourceName(original);
        // 视频任务先把路径留空，处理完成后替换成“最危险帧”的快照
        task.setImagePath("");
        task.setOwnSpeed(BigDecimal.valueOf(ownSpeedKmh == null ? 0 : ownSpeedKmh));
        task.setStatus("PENDING");
        task.setMediaType("VIDEO");
        task.setFrameCount(0);
        task.setDurationMs(0);
        task.setWorstTimeMs(0);
        taskMapper.insert(task);

        String plateNo = null;
        if (vehicleId != null) {
            Vehicle vehicle = vehicleMapper.findById(vehicleId);
            plateNo = vehicle == null ? null : vehicle.getPlateNo();
        }

        long begin = System.currentTimeMillis();
        VideoDetectResult result;
        try {
            taskMapper.updateStatus(task.getId(), "RUNNING", null);
            result = detectClient.detectVideo(bytes, original, frameLimit, interval);
        } catch (Exception e) {
            log.error("调用视频检测失败, taskId={}", task.getId(), e);
            taskMapper.updateStatus(task.getId(), "FAILED", "视频检测失败：" + e.getMessage());
            throw new BizException(500, "视频检测服务调用失败，请确认 detect-service 已启动");
        }
        if (result == null || result.getFrames() == null || result.getFrames().isEmpty()) {
            taskMapper.updateStatus(task.getId(), "FAILED", "视频检测返回空结果");
            throw new BizException(500, "未能从视频中抽取到有效画面，请换一段车载视角视频");
        }

        double speed = task.getOwnSpeed().doubleValue();
        List<DetectionFrame> timeline = new ArrayList<>();
        VideoDetectResult.Frame worst = null;
        double worstScore = -1;
        int worstRank = -1;
        for (VideoDetectResult.Frame frame : result.getFrames()) {
            int frameWidth = frame.getWidth() == null ? 0 : frame.getWidth();
            int frameHeight = frame.getHeight() == null ? 0 : frame.getHeight();
            FrameOutcome frameOutcome = processFrame(task, frame.getObjects(), frameWidth, frameHeight, speed, plateNo);

            DetectionFrame record = new DetectionFrame();
            record.setTaskId(task.getId());
            record.setFrameIndex(frame.getIndex());
            record.setTimeMs(frame.getTimeMs());
            record.setObjectCount(frameOutcome.getObjects().size());
            record.setRiskLevel(frameOutcome.getLevel());
            record.setMaxScore(frameOutcome.getScore());
            timeline.add(record);

            double score = frameOutcome.getScore() == null ? 0 : frameOutcome.getScore().doubleValue();
            int rank = RiskEngine.rank(frameOutcome.getLevel());
            if (worst == null || score > worstScore || (score == worstScore && rank > worstRank)) {
                worst = frame;
                worstScore = score;
                worstRank = rank;
            }
        }

        int imageWidth = result.getWidth() == null ? 0 : result.getWidth();
        int imageHeight = result.getHeight() == null ? 0 : result.getHeight();
        String imagePath = "";
        if (worst != null && worst.getImage() != null && !worst.getImage().isEmpty()) {
            try {
                byte[] jpg = Base64.getDecoder().decode(worst.getImage());
                String frameName = UUID.randomUUID().toString().replace("-", "") + ".jpg";
                Files.write(dir.resolve(frameName), jpg);
                imagePath = dayDir + "/" + frameName;
                imageWidth = worst.getWidth() == null ? imageWidth : worst.getWidth();
                imageHeight = worst.getHeight() == null ? imageHeight : worst.getHeight();
            } catch (Exception e) {
                log.warn("最危险帧快照保存失败, taskId={}", task.getId(), e);
            }
        }

        // 目标明细与预警只落“风险最高的一帧”，完整过程留在 detection_frame 时间轴里
        FrameOutcome finalOutcome = worst == null
                ? new FrameOutcome()
                : processFrame(task, worst.getObjects(), imageWidth, imageHeight, speed, plateNo);

        task.setImagePath(imagePath);
        task.setImageWidth(imageWidth);
        task.setImageHeight(imageHeight);
        task.setObjectCount(finalOutcome.getObjects().size());
        task.setRiskLevel(finalOutcome.getLevel());
        task.setMaxScore(finalOutcome.getScore());
        task.setCostMs(result.getElapsedMs() == null
                ? (int) (System.currentTimeMillis() - begin)
                : result.getElapsedMs());
        task.setFrameCount(timeline.size());
        task.setDurationMs(result.getDurationMs() == null ? 0 : result.getDurationMs());
        task.setWorstTimeMs(worst == null || worst.getTimeMs() == null ? 0 : worst.getTimeMs());
        task.setStatus("DONE");
        taskMapper.updateResult(task);

        if (!finalOutcome.getObjects().isEmpty()) {
            objectMapper.batchInsert(finalOutcome.getObjects());
        }
        if (!finalOutcome.getWarnings().isEmpty()) {
            warningMapper.batchInsert(finalOutcome.getWarnings());
        }
        frameMapper.batchInsert(timeline);

        if (!finalOutcome.getWarnings().isEmpty()) {
            int pushCount = Math.min(3, finalOutcome.getWarnings().size());
            for (int i = 0; i < pushCount; i++) {
                WarningRecord item = finalOutcome.getWarnings().get(i);
                alertHandler.push(AlertMessage.of(item, task.getId(), plateNo), user.getId());
            }
        }

        TaskDetailVO vo = new TaskDetailVO();
        task.setCreateTime(LocalDateTime.now());
        vo.setTask(task);
        vo.setObjects(finalOutcome.getObjects());
        vo.setWarnings(finalOutcome.getWarnings());
        vo.setFrames(timeline);
        return vo;
    }

    /**
     * 单帧处理结果（目标 + 预警 + 该帧最高风险），供单图与视频两条链路复用
     */
    @Data
    private static class FrameOutcome {
        private List<DetectionObject> objects = new ArrayList<>();
        private List<WarningRecord> warnings = new ArrayList<>();
        private String level;
        private BigDecimal score = BigDecimal.ZERO;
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
        if ("VIDEO".equals(task.getMediaType())) {
            vo.setFrames(frameMapper.listByTask(taskId));
        }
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
