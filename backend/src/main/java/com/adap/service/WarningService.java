package com.adap.service;

import com.adap.common.PageResult;
import com.adap.dto.WarningQuery;
import com.adap.entity.WarningRecord;

public interface WarningService {

    PageResult<WarningRecord> page(WarningQuery query);

    WarningRecord detail(Long id);

    void handle(Long id, String remark);
}
