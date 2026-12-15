package com.adap.service.impl;

import com.adap.common.BizException;
import com.adap.common.PageResult;
import com.adap.entity.User;
import com.adap.mapper.UserMapper;
import com.adap.service.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public PageResult<User> page(String keyword, int page, int size) {
        int p = Math.max(page, 1);
        int s = Math.min(Math.max(size, 1), 100);
        String kw = keyword == null || keyword.trim().isEmpty() ? null : "%" + keyword.trim() + "%";
        long total = userMapper.count(kw);
        List<User> list = total == 0 ? Collections.emptyList() : userMapper.page(kw, (p - 1) * s, s);
        return PageResult.of(total, list);
    }

    @Override
    public void create(String username, String password, String realName, String role) {
        if (username == null || username.trim().length() < 3) {
            throw new BizException("账号至少 3 个字符");
        }
        if (password == null || password.length() < 6) {
            throw new BizException("密码至少 6 位");
        }
        if (userMapper.findByUsername(username.trim()) != null) {
            throw new BizException("账号已存在");
        }
        User user = new User();
        user.setUsername(username.trim());
        user.setPassword(passwordEncoder.encode(password));
        user.setRealName(realName);
        user.setRole("ADMIN".equals(role) ? "ADMIN" : "USER");
        user.setStatus(1);
        userMapper.insert(user);
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        User user = userMapper.findById(id);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        if ("admin".equals(user.getUsername()) && status != null && status == 0) {
            throw new BizException("默认管理员账号不允许停用");
        }
        userMapper.updateStatus(id, status == null ? 1 : status);
    }

    @Override
    public void resetPassword(Long id, String password) {
        if (password == null || password.length() < 6) {
            throw new BizException("密码至少 6 位");
        }
        if (userMapper.findById(id) == null) {
            throw new BizException(404, "用户不存在");
        }
        userMapper.updatePassword(id, passwordEncoder.encode(password));
    }
}
