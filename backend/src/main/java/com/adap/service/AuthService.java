package com.adap.service;

import com.adap.dto.LoginRequest;

import java.util.Map;

public interface AuthService {

    /** 登录，返回 token 与用户信息 */
    Map<String, Object> login(LoginRequest request);
}
