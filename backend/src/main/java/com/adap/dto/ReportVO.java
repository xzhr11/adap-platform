package com.adap.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 统计报表数据（最近 N 天）
 */
@Data
public class ReportVO {

    private int days;
    /** 每日检测任务数 */
    private List<StatItem> taskTrend = new ArrayList<>();
    /** 每日预警数 */
    private List<StatItem> warningTrend = new ArrayList<>();
    /** 目标类别分布 */
    private List<StatItem> labelDist = new ArrayList<>();
    /** 风险等级分布 */
    private List<StatItem> levelDist = new ArrayList<>();
    /** 预警类型分布 */
    private List<StatItem> typeDist = new ArrayList<>();

    private long totalTasks;
    private long totalWarnings;
    private long handledWarnings;
    /** 预警处置率（百分比，保留 1 位小数） */
    private double handledRate;
}
