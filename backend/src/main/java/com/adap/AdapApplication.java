package com.adap;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 电动车辅助驾驶感知与预警平台 启动类
 */
@SpringBootApplication
@MapperScan("com.adap.mapper")
public class AdapApplication {

    public static void main(String[] args) {
        SpringApplication.run(AdapApplication.class, args);
    }
}
