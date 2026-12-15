package com.adap.service;

import com.adap.common.PageResult;
import com.adap.entity.User;

public interface UserService {

    PageResult<User> page(String keyword, int page, int size);

    void create(String username, String password, String realName, String role);

    void updateStatus(Long id, Integer status);

    void resetPassword(Long id, String password);
}
