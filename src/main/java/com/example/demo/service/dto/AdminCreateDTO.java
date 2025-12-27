package com.example.demo.service.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;

@Data
public class AdminCreateDTO {
    @NotBlank(message = "账号不能为空")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;

    @NotBlank(message = "昵称不能为空")
    private String nickname;

    private String phone;

    // 为了防止误操作，我们可以加一个简单的“开发密钥”
    // 只有输入正确的密钥（比如 "dev123"）才能创建
    private String devSecret;
}