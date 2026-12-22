package com.adap.service.impl;

import com.adap.common.BizException;
import com.adap.common.DateUtil;
import com.adap.common.LoginUser;
import com.adap.common.PageResult;
import com.adap.dto.WarningQuery;
import com.adap.entity.DetectionTask;
import com.adap.entity.WarningRecord;
import com.adap.mapper.DetectionTaskMapper;
import com.adap.mapper.WarningMapper;
import com.adap.service.WarningService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Service
public class WarningServiceImpl implements WarningService {

    private final WarningMapper warningMapper;
    private final DetectionTaskMapper taskMapper;

    public WarningServiceImpl(WarningMapper warningMapper, DetectionTaskMapper taskMapper) {
        this.warningMapper = warningMapper;
        this.taskMapper = taskMapper;
    }

    @Override
    public PageResult<WarningRecord> page(WarningQuery query, LoginUser user) {
        // 操作员只能看到自己提交任务产生的预警
        if (!user.isAdmin()) {
            query.setOnlyUserId(user.getId());
        }
        query.setStartDate(DateUtil.startOfDay(query.getStartDate()));
        query.setEndDate(DateUtil.endOfDay(query.getEndDate()));
        long total = warningMapper.count(query);
        List<WarningRecord> list = total == 0 ? Collections.emptyList() : warningMapper.page(query);
        return PageResult.of(total, list);
    }

    @Override
    public WarningRecord detail(Long id, LoginUser user) {
        WarningRecord record = warningMapper.findById(id);
        if (record == null) {
            throw new BizException(404, "预警记录不存在");
        }
        checkOwnership(record, user);
        return record;
    }

    @Override
    public void handle(Long id, String remark, LoginUser user) {
        WarningRecord record = warningMapper.findById(id);
        if (record == null) {
            throw new BizException(404, "预警记录不存在");
        }
        checkOwnership(record, user);
        if (record.getHandled() != null && record.getHandled() == 1) {
            throw new BizException("该预警已处置，无需重复操作");
        }
        String text = remark == null || remark.trim().isEmpty() ? "已确认并记录" : remark.trim();
        warningMapper.handle(id, text, LocalDateTime.now());
    }

    /** 操作员只能操作自己任务产生的预警 */
    private void checkOwnership(WarningRecord record, LoginUser user) {
        if (user.isAdmin() || record.getTaskId() == null) {
            return;
        }
        DetectionTask task = taskMapper.findById(record.getTaskId());
        if (task == null || !user.getId().equals(task.getUserId())) {
            throw new BizException(403, "无权查看或处置他人任务产生的预警");
        }
    }
}
