package com.adap.entity;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 视频抽帧检测的逐帧结果。
 * 只存“结论”（每帧目标数、最高风险、最高风险分），不存帧图片，
 * 避免一张长视频把数据库撑大；最危险帧的图像单独存到任务上。
 */
@Data
public class DetectionFrame {

    private Long id;
    private Long taskId;
    /** 帧号（视频原始帧序号） */
    private Integer frameIndex;
    /** 该帧在视频中的时间点（毫秒） */
    private Integer timeMs;
    private Integer objectCount;
    private String riskLevel;
    private BigDecimal maxScore;
}
