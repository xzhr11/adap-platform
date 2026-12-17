package com.adap.service.impl;

import com.adap.common.BizException;
import com.adap.common.DateUtil;
import com.adap.common.PageResult;
import com.adap.dto.WarningQuery;
import com.adap.entity.WarningRecord;
import com.adap.mapper.WarningMapper;
import com.adap.service.WarningService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Service
public class WarningServiceImpl implements WarningService {

    private final WarningMapper warningMapper;

    public WarningServiceImpl(WarningMapper warningMapper) {
        this.warningMapper = warningMapper;
    }

    @Override
    public PageResult<WarningRecord> page(WarningQuery query) {
        query.setStartDate(DateUtil.startOfDay(query.getStartDate()));
        query.setEndDate(DateUtil.endOfDay(query.getEndDate()));
        long total = warningMapper.count(query);
        List<WarningRecord> list = total == 0 ? Collections.emptyList() : warningMapper.page(query);
        return PageResult.of(total, list);
    }

    @Override
    public WarningRecord detail(Long id) {
        WarningRecord record = warningMapper.findById(id);
        if (record == null) {
            throw new BizException(404, "预警记录不存在");
        }
        return record;
    }

    @Override
    public void handle(Long id, String remark) {
        WarningRecord record = warningMapper.findById(id);
        if (record == null) {
            throw new BizException(404, "预警记录不存在");
        }
        if (record.getHandled() != null && record.getHandled() == 1) {
            throw new BizException("该预警已处置，无需重复操作");
        }
        String text = remark == null || remark.trim().isEmpty() ? "已确认并记录" : remark.trim();
        warningMapper.handle(id, text, LocalDateTime.now());
    }
}
