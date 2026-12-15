package com.adap.controller;

import com.adap.common.BizException;
import com.adap.common.PageResult;
import com.adap.common.Result;
import com.adap.common.UserContext;
import com.adap.entity.User;
import com.adap.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 用户管理（仅管理员）
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public Result<PageResult<User>> page(@RequestParam(required = false) String keyword,
                                         @RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "10") int size) {
        requireAdmin();
        return Result.ok(userService.page(keyword, page, size));
    }

    @PostMapping
    public Result<Void> create(@RequestBody Map<String, String> body) {
        requireAdmin();
        userService.create(body.get("username"), body.get("password"),
                body.get("realName"), body.get("role"));
        return Result.ok();
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        requireAdmin();
        userService.updateStatus(id, status);
        return Result.ok();
    }

    @PutMapping("/{id}/password")
    public Result<Void> resetPassword(@PathVariable Long id, @RequestBody Map<String, String> body) {
        requireAdmin();
        userService.resetPassword(id, body.get("password"));
        return Result.ok();
    }

    private void requireAdmin() {
        if (!UserContext.require().isAdmin()) {
            throw new BizException(403, "仅管理员可进行用户管理");
        }
    }
}
