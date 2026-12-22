package com.adap.service;

import com.adap.common.LoginUser;
import com.adap.common.PageResult;
import com.adap.dto.WarningQuery;
import com.adap.entity.WarningRecord;

public interface WarningService {

    PageResult<WarningRecord> page(WarningQuery query, LoginUser user);

    WarningRecord detail(Long id, LoginUser user);

    void handle(Long id, String remark, LoginUser user);
}
