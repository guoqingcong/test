package com.example.demo.service.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;

@Data
public class LoginDTO {
    @NotBlank(message = "账号不能为空")
    private String account; // 支持邮箱或手机号

    @NotBlank(message = "密码不能为空")
    private String password;

    /**
     * 登录类型
     * 可选值: "email" 或 "phone"
     */
    @NotBlank(message = "登录类型不能为空")
    private String type;
}