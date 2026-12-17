package com.adap.dto;

import lombok.Data;

import javax.validation.constraints.Size;

/**
 * 预警处置表单
 */
@Data
public class HandleForm {

    @Size(max = 200, message = "处置说明不能超过 200 个字符")
    private String remark;
}
