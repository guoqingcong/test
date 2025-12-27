package com.example.demo.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.demo.common.annotation.LogOperation;
import com.example.demo.entity.User;
import com.example.demo.service.UserService;
import com.example.demo.service.dto.UserQueryDTO;
import com.example.demo.utils.Result;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/admin/users")
public class AdminUserController {

    @Autowired
    private UserService userService;

    /**
     * 1. 分页获取用户列表
     */
    @GetMapping
    public Result<Page<User>> listUsers(UserQueryDTO query) {
        // 逻辑已下沉到 Service
        return Result.success(userService.queryUsers(query));
    }

    /**
     * 2. 修改用户状态 (封号/解封)
     */
    @LogOperation(module = "用户管理", operation = "修改用户状态")
    @PutMapping("/{id}/status")
    public Result<String> updateUserStatus(@PathVariable Long id, @RequestParam Integer status) {
        userService.changeStatus(id, status);
        return Result.success("用户状态更新成功");
    }

    /**
     * 3. 重置用户密码
     */
    @LogOperation(module = "用户管理", operation = "重置密码")
    @PutMapping("/{id}/password")
    public Result<String> resetPassword(
            @PathVariable Long id,
            @RequestParam String password
    ) {
        // 简单校验
        if (password.length() < 6) {
            return Result.error("密码长度至少6位");
        }

        userService.resetPassword(id, password);
        return Result.success("密码重置成功");
    }

    /**
     * 导出用户列表
     */
    @LogOperation(module = "用户管理", operation = "导出报表") // 日志注解依然加在 Controller
    @GetMapping("/export")
    public void exportUsers(HttpServletResponse response) throws IOException {
        userService.exportUsers(response);
    }
}