package com.adap.entity;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 检测目标明细
 */
@Data
public class DetectionObject {

    private Long id;
    private Long taskId;
    private String label;
    private String labelCn;
    private Integer classId;
    private BigDecimal confidence;
    private Integer bboxX;
    private Integer bboxY;
    private Integer bboxW;
    private Integer bboxH;
    private BigDecimal distanceM;
    private String riskLevel;
    private BigDecimal riskScore;
}
