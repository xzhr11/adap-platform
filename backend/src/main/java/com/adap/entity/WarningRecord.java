package com.adap.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 预警记录
 */
@Data
public class WarningRecord {

    private Long id;
    private Long taskId;
    private Long vehicleId;
    private String plateNo;
    private String warnType;
    private String level;
    private String title;
    private String detail;
    private String objectLabel;
    private BigDecimal confidence;
    private BigDecimal distanceM;
    private Integer handled;
    private String handleRemark;
    private LocalDateTime handleTime;
    /** AI 生成的处置建议（豆包大模型或规则兜底） */
    private String aiSuggestion;
    private LocalDateTime aiSuggestionTime;
    private LocalDateTime createTime;
}
