package com.adap.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 电动车档案
 */
@Data
public class Vehicle {

    private Long id;
    private String plateNo;
    private String model;
    private String driverName;
    private Integer status;
    private String remark;
    private LocalDateTime createTime;
}
