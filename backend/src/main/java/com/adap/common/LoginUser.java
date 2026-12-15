package com.adap.common;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 登录用户信息（存放于 ThreadLocal，供 Service 层取当前操作人）
 */
@Data
@AllArgsConstructor
public class LoginUser {

    private Long id;
    private String username;
    private String realName;
    private String role;

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}
