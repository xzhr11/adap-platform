package com.adap.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 车载感知设备（摄像头 / 车载终端 / 雷达），可绑定到具体车辆
 */
@Data
public class Device {

    private Long id;
    private String deviceNo;
    private String name;
    /** CAMERA 摄像头 / TERMINAL 车载终端 / RADAR 毫米波雷达 */
    private String type;
    private Long vehicleId;
    /** 1 在线 / 0 停用 */
    private Integer status;
    private LocalDate installDate;
    private String remark;
    private LocalDateTime createTime;

    /** 归属人（登记/负责该设备的用户） */
    private Long userId;

    /** 关联查询字段：绑定车辆的车牌号 */
    private String plateNo;

    /** 关联查询字段：归属人姓名 */
    private String ownerName;
}
