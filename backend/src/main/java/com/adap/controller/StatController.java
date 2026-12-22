package com.adap.controller;

import com.adap.common.Result;
import com.adap.common.UserContext;
import com.adap.dto.DashboardVO;
import com.adap.dto.ReportVO;
import com.adap.service.StatService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 统计接口
 */
@RestController
@RequestMapping("/api/stats")
public class StatController {

    private final StatService statService;

    public StatController(StatService statService) {
        this.statService = statService;
    }

    @GetMapping("/dashboard")
    public Result<DashboardVO> dashboard() {
        return Result.ok(statService.dashboard(UserContext.require()));
    }

    @GetMapping("/report")
    public Result<ReportVO> report(@RequestParam(defaultValue = "7") int days) {
        return Result.ok(statService.report(days, UserContext.require()));
    }
}
