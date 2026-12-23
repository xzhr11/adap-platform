package com.adap.service.impl;

import com.adap.common.BizException;
import com.adap.common.JwtUtil;
import com.adap.common.UserContext;
import com.adap.config.AppProperties;
import com.adap.dto.LoginRequest;
import com.adap.entity.User;
import com.adap.mapper.UserMapper;
import com.adap.service.AuthService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties properties;

    public AuthServiceImpl(UserMapper userMapper, PasswordEncoder passwordEncoder, AppProperties properties) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    @Override
    public Map<String, Object> login(LoginRequest request) {
        User user = userMapper.findByUsername(request.getUsername().trim());
        // 统一提示，避免暴露账号是否存在
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BizException(400, "账号或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(403, "账号已停用，请联系管理员");
        }
        String token = JwtUtil.sign(user.getId(), user.getUsername(), user.getRole(),
                properties.getJwtSecret(), properties.getJwtExpireHours() * 3600);

        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        Map<String, Object> info = new HashMap<>();
        info.put("id", user.getId());
        info.put("username", user.getUsername());
        info.put("realName", user.getRealName());
        info.put("role", user.getRole());
        data.put("user", info);
        return data;
    }

    @Override
    public void changePassword(String oldPassword, String newPassword) {
        Long uid = UserContext.require().getId();
        User user = userMapper.findById(uid);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        if (oldPassword == null || !passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new BizException(400, "原密码不正确");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new BizException("新密码至少 6 位");
        }
        if (newPassword.equals(oldPassword)) {
            throw new BizException("新密码不能与原密码相同");
        }
        userMapper.updatePassword(uid, passwordEncoder.encode(newPassword));
    }
}
