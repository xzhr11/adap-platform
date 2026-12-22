package com.adap.dto;

import lombok.Data;

/**
 * 预警记录分页查询条件
 */
@Data
public class WarningQuery {

    private Integer page = 1;
    private Integer size = 10;
    private String level;
    private String warnType;
    private Integer handled;
    private String keyword;
    private String startDate;
    private String endDate;
    private Long taskId;

    /** 仅查询该用户任务产生的预警（操作员数据隔离用） */
    private Long onlyUserId;

    /** 供 MyBatis 使用的模糊匹配串 */
    public String getKeywordLike() {
        return keyword == null || keyword.trim().isEmpty() ? null : "%" + keyword.trim() + "%";
    }

    public int getOffset() {
        int p = page == null || page < 1 ? 1 : page;
        int s = size == null || size < 1 ? 10 : size;
        return (p - 1) * s;
    }
}
