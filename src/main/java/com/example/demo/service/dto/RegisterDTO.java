package com.example.demo.service.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Data
public class RegisterDTO {
    // 邮箱和手机号二选一，逻辑在Service层处理
    private String email;
    private String phone;

    @NotBlank(message = "验证码不能为空")
    @Size(min = 6, max = 6, message = "验证码必须为6位")
    private String code;

    @NotBlank(message = "密码不能为空")
    // 长度校验由注解处理，复杂度校验由Service处理
    @Size(min = 8, max = 16, message = "密码长度需在8-16位之间")
    private String password;
}