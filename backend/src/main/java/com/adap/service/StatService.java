package com.adap.service;

import com.adap.common.LoginUser;
import com.adap.dto.DashboardVO;
import com.adap.dto.ReportVO;

public interface StatService {

    /** 工作台首页数据 */
    DashboardVO dashboard(LoginUser user);

    /** 统计报表（最近 N 天） */
    ReportVO report(int days, LoginUser user);
}
