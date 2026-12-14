package com.adap.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统用户
 */
@Data
public class User {

    private Long id;
    private String username;

    /** BCrypt 密文，不返回给前端 */
    @JsonIgnore
    private String password;

    private String realName;
    private String role;
    private Integer status;
    private LocalDateTime createTime;
}
