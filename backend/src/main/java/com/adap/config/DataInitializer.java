package com.adap.config;

import com.adap.entity.User;
import com.adap.mapper.UserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 启动时确保默认账号可用：
 * SQL 脚本中密码为占位符 {init}，首次启动会替换为 123456 的 BCrypt 密文，
 * 避免在脚本里写死明文密码或固定哈希。
 */
@Slf4j
@Component
public class DataInitializer implements CommandLineRunner {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        initAccount("admin", "系统管理员", "ADMIN");
        initAccount("operator", "巡检员", "USER");
    }

    private void initAccount(String username, String realName, String role) {
        User user = userMapper.findByUsername(username);
        String encoded = passwordEncoder.encode("123456");
        if (user == null) {
            User create = new User();
            create.setUsername(username);
            create.setPassword(encoded);
            create.setRealName(realName);
            create.setRole(role);
            create.setStatus(1);
            userMapper.insert(create);
            log.info("已创建默认账号：{}", username);
        } else if (user.getPassword() == null || !user.getPassword().startsWith("$2")) {
            userMapper.updatePassword(user.getId(), encoded);
            log.info("已初始化默认密码：{}", username);
        }
    }
}
