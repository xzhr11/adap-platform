package com.adap.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.client.RestTemplate;

/**
 * 基础 Bean 配置
 */
@Configuration
public class BeanConfig {

    /** 密码加密器：BCrypt */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** 调用 Python 检测服务的 HTTP 客户端（超时时间在 Service 内按配置设置） */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
