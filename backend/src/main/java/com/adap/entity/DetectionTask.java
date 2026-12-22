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
    /** 素材类型：IMAGE 图片检测 / VIDEO 视频抽帧检测 */
    private String mediaType;
    /** 视频任务实际参与推理的帧数，图片任务为 1 */
    private Integer frameCount;
    /** 视频总时长（毫秒），图片任务为 0 */
    private Integer durationMs;
    /** 风险最高的一帧在视频中的时刻（毫秒） */
    private Integer worstTimeMs;
    private LocalDateTime createTime;

    /** 关联查询字段：车牌号 */
    private String plateNo;
    /** 关联查询字段：提交人 */
    private String userName;
}
