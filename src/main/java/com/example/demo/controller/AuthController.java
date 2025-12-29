package com.example.demo.controller;

import com.example.demo.entity.User;
import com.example.demo.service.AuthService;
import com.example.demo.service.UserService;
import com.example.demo.service.dto.LoginDTO;
import com.example.demo.service.dto.RegisterDTO;
import com.example.demo.service.dto.ResetPasswordDTO;
import com.example.demo.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.constraints.NotBlank;

@RestController
@RequestMapping("/auth")
@Validated
public class AuthController {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserService userService;

    /**
     * 发送验证码
     * 前端 GET/POST 传参 ?target=xxx
     */
    @PostMapping("/send-code")
    public Result<String> sendCode(
            @RequestParam @NotBlank String target,
            @RequestParam @NotBlank String type // 新增：接收 'register' 或 'reset'
    ) {
        authService.sendCode(target, type);
        return Result.success("验证码发送成功");
    }

    /**
     * 注册
     */
    @PostMapping("/register")
    public Result<String> register(@RequestBody @Validated RegisterDTO dto) {
        authService.register(dto);
        return Result.success("注册成功");
    }

    /**
     * 登录
     */
    @PostMapping("/login")
    public Result<String> login(@RequestBody @Validated LoginDTO dto) {
        String token = authService.login(dto);
        return Result.success("登录成功", token);
    }
    /**
     * 忘记密码
     */
    @PostMapping("/reset-password")
    public Result<String> resetPassword(@RequestBody @Validated ResetPasswordDTO dto) {
        authService.resetPassword(dto);
        return Result.success("密码重置成功，请重新登录");
    }

    /**
     * 获取当前登录用户信息 (需携带 Token)
     */
    @GetMapping("/info")
    public Result<User> getUserInfo(@RequestAttribute(value = "uid",required = false) Long uid) {
        // 1. 根据拦截器解析的 uid 查询用户
        User user = userService.getById(uid);

        if (user == null) {
            return Result.error("用户不存在");
        }

        // 2. 🔥 敏感信息脱敏 (非常重要！)
        user.setPassword(null);
        // 如果有 salt 或 openid 等敏感字段也要置空

        return Result.success(user);
    }

}