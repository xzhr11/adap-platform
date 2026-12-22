package com.adap.service.impl;

import com.adap.common.DateUtil;
import com.adap.common.LoginUser;
import com.adap.dto.DashboardVO;
import com.adap.dto.ReportVO;
import com.adap.dto.StatItem;
import com.adap.dto.WarningQuery;
import com.adap.entity.DetectionTask;
import com.adap.entity.WarningRecord;
import com.adap.mapper.DetectionObjectMapper;
import com.adap.mapper.DetectionTaskMapper;
import com.adap.mapper.WarningMapper;
import com.adap.service.StatService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 统计服务：所有数字均来自数据库真实记录，不写死任何指标
 */
@Service
public class StatServiceImpl implements StatService {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MM-dd");

    private final DetectionTaskMapper taskMapper;
    private final DetectionObjectMapper objectMapper;
    private final WarningMapper warningMapper;

    public StatServiceImpl(DetectionTaskMapper taskMapper,
                           DetectionObjectMapper objectMapper,
                           WarningMapper warningMapper) {
        this.taskMapper = taskMapper;
        this.objectMapper = objectMapper;
        this.warningMapper = warningMapper;
    }

    @Override
    public DashboardVO dashboard(LoginUser user) {
        // 操作员只看自己的数据：userId 为 null 表示全站
        Long scope = user.isAdmin() ? null : user.getId();
        DashboardVO vo = new DashboardVO();
        vo.setTodayTasks(taskMapper.countToday(scope));
        vo.setTodayWarnings(warningMapper.countToday(scope));
        vo.setUnhandledWarnings(warningMapper.countUnhandled(scope));
        vo.setTotalTasks(taskMapper.countAll(scope));
        Double avg = taskMapper.avgCost(scope);
        vo.setAvgCostMs(avg == null ? 0 : Math.round(avg));

        // 近 7 天预警趋势（按天分组在 Java 侧完成，避免依赖数据库日期函数）
        vo.setTrend(buildTrend(warningMapper.listSince(DateUtil.daysAgoStart(7), scope), 7));

        List<StatItem> labels = objectMapper.labelDistribution(null, scope);
        vo.setLabelDist(labels.size() > 8 ? new ArrayList<>(labels.subList(0, 8)) : labels);
        vo.setLevelDist(sortByLevel(warningMapper.levelDistribution(null, scope)));
        vo.setRecentTasks(taskMapper.recent(6, scope));
        return vo;
    }

    @Override
    public ReportVO report(int days, LoginUser user) {
        int d = Math.min(Math.max(days, 1), 90);
        String start = DateUtil.daysAgoStart(d);
        Long scope = user.isAdmin() ? null : user.getId();

        ReportVO vo = new ReportVO();
        vo.setDays(d);

        List<DetectionTask> tasks = taskMapper.listSince(start, scope);
        List<WarningRecord> warnings = warningMapper.listSince(start, scope);

        vo.setTaskTrend(buildTaskTrend(tasks, d));
        vo.setWarningTrend(buildTrend(warnings, d));
        vo.setLabelDist(objectMapper.labelDistribution(start, scope));
        vo.setLevelDist(sortByLevel(warningMapper.levelDistribution(start, scope)));
        vo.setTypeDist(warningMapper.typeDistribution(start, scope));
        vo.setTotalTasks(tasks.size());
        vo.setTotalWarnings(warnings.size());

        WarningQuery handledQuery = new WarningQuery();
        handledQuery.setHandled(1);
        handledQuery.setStartDate(start);
        handledQuery.setEndDate(DateUtil.endOfDay(LocalDate.now().toString()));
        handledQuery.setOnlyUserId(scope);
        long handled = warningMapper.count(handledQuery);
        vo.setHandledWarnings(handled);
        vo.setHandledRate(warnings.isEmpty() ? 0
                : Math.round(handled * 1000.0 / warnings.size()) / 10.0);
        return vo;
    }

    /** 按天统计预警数量 */
    private List<StatItem> buildTrend(List<WarningRecord> records, int days) {
        Map<String, Long> counter = dayKeys(days);
        for (WarningRecord record : records) {
            if (record.getCreateTime() == null) {
                continue;
            }
            String key = record.getCreateTime().format(DAY);
            counter.computeIfPresent(key, (k, v) -> v + 1);
        }
        List<StatItem> list = new ArrayList<>();
        counter.forEach((k, v) -> list.add(new StatItem(k, v)));
        return list;
    }

    /** 按天统计检测任务数量 */
    private List<StatItem> buildTaskTrend(List<DetectionTask> tasks, int days) {
        Map<String, Long> counter = dayKeys(days);
        for (DetectionTask task : tasks) {
            if (task.getCreateTime() == null) {
                continue;
            }
            String key = task.getCreateTime().format(DAY);
            counter.computeIfPresent(key, (k, v) -> v + 1);
        }
        List<StatItem> list = new ArrayList<>();
        counter.forEach((k, v) -> list.add(new StatItem(k, v)));
        return list;
    }

    /** 生成最近 N 天的空计数器，保证趋势图 X 轴连续 */
    private Map<String, Long> dayKeys(int days) {
        Map<String, Long> map = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();
        for (int i = days - 1; i >= 0; i--) {
            map.put(today.minusDays(i).format(DAY), 0L);
        }
        return map;
    }

    /** 风险等级固定按 高→中→低 排序 */
    private List<StatItem> sortByLevel(List<StatItem> list) {
        List<StatItem> result = new ArrayList<>();
        for (String level : new String[]{"HIGH", "MEDIUM", "LOW"}) {
            list.stream().filter(i -> level.equals(i.getName())).findFirst().ifPresent(result::add);
        }
        return result;
    }
}
