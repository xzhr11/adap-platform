package com.adap.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统计项：名称 + 数值
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StatItem {

    private String name;
    private long value;
}
