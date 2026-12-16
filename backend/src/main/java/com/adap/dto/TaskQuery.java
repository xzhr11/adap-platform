package com.adap.dto;

import lombok.Data;

/**
 * 检测任务分页查询条件
 */
@Data
public class TaskQuery {

    private Integer page = 1;
    private Integer size = 10;
    /** 风险等级过滤 */
    private String riskLevel;
    /** 任务状态过滤 */
    private String status;
    private Long vehicleId;
    /** 文件名/车牌模糊搜索 */
    private String keyword;
    private String startDate;
    private String endDate;
    /** 普通用户只能看自己的任务 */
    private Long onlyUserId;

    /** 供 MyBatis 使用的模糊匹配串，避免在 SQL 中依赖数据库字符串函数 */
    public String getKeywordLike() {
        return keyword == null || keyword.trim().isEmpty() ? null : "%" + keyword.trim() + "%";
    }

    public int getOffset() {
        int p = page == null || page < 1 ? 1 : page;
        int s = size == null || size < 1 ? 10 : size;
        return (p - 1) * s;
    }
}
