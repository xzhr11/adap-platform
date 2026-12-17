package com.adap.dto;

import com.adap.entity.DetectionTask;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 工作台首页聚合数据
 */
@Data
public class DashboardVO {

    /** 今日检测任务数 */
    private long todayTasks;
    /** 今日预警数 */
    private long todayWarnings;
    /** 未处理预警数 */
    private long unhandledWarnings;
    /** 累计检测任务 */
    private long totalTasks;
    /** 平均推理耗时（毫秒） */
    private long avgCostMs;

    /** 近 7 天预警趋势 */
    private List<StatItem> trend = new ArrayList<>();
    /** 目标类别分布 */
    private List<StatItem> labelDist = new ArrayList<>();
    /** 风险等级分布 */
    private List<StatItem> levelDist = new ArrayList<>();
    /** 最近检测任务 */
    private List<DetectionTask> recentTasks = new ArrayList<>();
}
