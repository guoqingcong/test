package com.example.demo.controller;

import com.example.demo.entity.Admin;
import com.example.demo.service.AdminService;
import com.example.demo.service.dto.AdminCreateDTO;
import com.example.demo.service.dto.AdminLoginDTO;
import com.example.demo.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/auth") // 区分于前台的 /auth
public class AdminAuthController {

    @Autowired
    private AdminService adminService;

    @PostMapping("/login")
    public Result<String> login(@RequestBody @Validated AdminLoginDTO dto) {
        String token = adminService.login(dto);
        return Result.success("管理员登录成功", token);
    }

    /**
     * 测试专用：创建管理员账号
     */
    @PostMapping("/create-test")
    public Result<String> createAdmin(@RequestBody @Validated AdminCreateDTO dto) {
        adminService.createAdmin(dto);
        return Result.success("管理员 [" + dto.getNickname() + "] 创建成功！");
    }

    /**
     * 获取管理员信息
     */
    @GetMapping("/info")
    public Result<Admin> getInfo(@RequestAttribute("uid") Long uid) {
        Admin admin = adminService.getById(uid);
        admin.setPassword(null); // 脱敏
        return Result.success(admin);
    }
}
