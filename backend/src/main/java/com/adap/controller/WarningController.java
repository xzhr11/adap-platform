package com.adap.controller;

import com.adap.common.PageResult;
import com.adap.common.Result;
import com.adap.common.UserContext;
import com.adap.dto.HandleForm;
import com.adap.dto.WarningQuery;
import com.adap.entity.WarningRecord;
import com.adap.service.WarningService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 预警记录查询与处置
 */
@RestController
@RequestMapping("/api/warnings")
public class WarningController {

    private final WarningService warningService;

    public WarningController(WarningService warningService) {
        this.warningService = warningService;
    }

    @GetMapping
    public Result<PageResult<WarningRecord>> page(WarningQuery query) {
        return Result.ok(warningService.page(query, UserContext.require()));
    }

    @GetMapping("/{id}")
    public Result<WarningRecord> detail(@PathVariable Long id) {
        return Result.ok(warningService.detail(id, UserContext.require()));
    }

    @PostMapping("/{id}/handle")
    public Result<Void> handle(@PathVariable Long id, @RequestBody(required = false) HandleForm form) {
        warningService.handle(id, form == null ? null : form.getRemark(), UserContext.require());
        return Result.ok();
    }
}
