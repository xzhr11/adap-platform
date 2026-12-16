package com.adap.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/**
 * 车辆新增/编辑表单
 */
@Data
public class VehicleForm {

    private Long id;

    @NotBlank(message = "车牌号不能为空")
    @Size(max = 20, message = "车牌号不能超过 20 个字符")
    private String plateNo;

    @Size(max = 50, message = "车型不能超过 50 个字符")
    private String model;

    @Size(max = 50, message = "责任人不能超过 50 个字符")
    private String driverName;

    private Integer status = 1;

    @Size(max = 200, message = "备注不能超过 200 个字符")
    private String remark;
}
