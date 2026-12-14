package com.adap.mapper;

import com.adap.entity.User;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户表 Mapper（SQL 见 resources/mapper/UserMapper.xml）
 */
public interface UserMapper {

    User findByUsername(@Param("username") String username);

    User findById(@Param("id") Long id);

    int insert(User user);

    int updatePassword(@Param("id") Long id, @Param("password") String password);

    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    List<User> page(@Param("keyword") String keyword, @Param("offset") int offset, @Param("size") int size);

    long count(@Param("keyword") String keyword);
}
