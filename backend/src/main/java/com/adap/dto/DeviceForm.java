package com.adap.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.time.LocalDate;

/**
 * 设备新增/编辑表单
 */
@Data
public class DeviceForm {

    private Long id;

    @NotBlank(message = "设备编号不能为空")
    @Size(max = 50, message = "设备编号不能超过 50 个字符")
    private String deviceNo;

    @NotBlank(message = "设备名称不能为空")
    @Size(max = 50, message = "设备名称不能超过 50 个字符")
    private String name;

    @NotBlank(message = "请选择设备类型")
    @Pattern(regexp = "CAMERA|TERMINAL|RADAR", message = "设备类型只能是摄像头 / 车载终端 / 毫米波雷达")
    private String type;

    /** 可空：不绑定车辆时仅作为备用设备登记 */
    private Long vehicleId;

    private Integer status = 1;

    /** 归属人：仅管理员可指定，操作员新增时自动归属自己 */
    private Long ownerId;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate installDate;

    @Size(max = 200, message = "备注不能超过 200 个字符")
    private String remark;
}
