package com.adap.dto;

import com.adap.entity.WarningRecord;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 实时预警推送消息体（通过 WebSocket 下发给页面右上角提示与监控大屏）
 */
@Data
public class AlertMessage {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    /** 风险等级 HIGH / MEDIUM / LOW */
    private String level;
    /** 预警标题，例如“前方车辆距离不足：小汽车” */
    private String title;
    /** 判定依据 */
    private String detail;
    /** 目标类别 */
    private String objectLabel;
    /** 估算距离（米） */
    private BigDecimal distanceM;
    /** 车牌号，可为空 */
    private String plateNo;
    /** 所属检测任务 */
    private Long taskId;
    /** 产生时间（HH:mm:ss） */
    private String time;

    public static AlertMessage of(WarningRecord warning, Long taskId, String plateNo) {
        AlertMessage msg = new AlertMessage();
        msg.setLevel(warning.getLevel());
        msg.setTitle(warning.getTitle());
        msg.setDetail(warning.getDetail());
        msg.setObjectLabel(warning.getObjectLabel());
        msg.setDistanceM(warning.getDistanceM());
        msg.setPlateNo(plateNo);
        msg.setTaskId(taskId);
        LocalDateTime createTime = warning.getCreateTime() == null ? LocalDateTime.now() : warning.getCreateTime();
        msg.setTime(createTime.format(TIME));
        return msg;
    }
}
