package com.adap.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 目标检测任务
 */
@Data
public class DetectionTask {

    private Long id;
    private Long userId;
    private Long vehicleId;
    private String sourceName;
    private String imagePath;
    private Integer imageWidth;
    private Integer imageHeight;
    private BigDecimal ownSpeed;
    private String status;
    private Integer objectCount;
    private String riskLevel;
    private BigDecimal maxScore;
    private Integer costMs;
    private String errorMsg;
    private LocalDateTime createTime;

    /** 关联查询字段：车牌号 */
    private String plateNo;
    /** 关联查询字段：提交人 */
    private String userName;
}
