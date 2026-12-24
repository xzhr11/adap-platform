package com.adap.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 预警量趋势预测：history 是最近 N 天实际值，predict 是未来若干天的预测值与区间
 */
@Data
public class ForecastVO {

    private List<StatItem> history = new ArrayList<>();
    private List<Point> predict = new ArrayList<>();
    /** 使用的方法说明，前端展示用 */
    private String method;

    @Data
    public static class Point {
        private String date;
        private double value;
        private double lower;
        private double upper;
    }
}
