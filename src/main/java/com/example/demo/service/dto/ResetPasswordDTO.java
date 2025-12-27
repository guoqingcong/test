package com.example.demo.service.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Data
public class ResetPasswordDTO {
    // 接收邮箱或手机号
    @NotBlank(message = "账号不能为空")
    private String target;

    @NotBlank(message = "验证码不能为空")
    @Size(min = 6, max = 6, message = "验证码长度错误")
    private String code;

    @NotBlank(message = "新密码不能为空")
    @Size(min = 8, max = 16, message = "密码长度需在8-16位之间")
    private String password;
}