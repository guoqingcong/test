package com.example.demo.service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 绑定信息 DTO
 * 用于手机号或邮箱的绑定/更换
 */
@Data
public class BindDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 目标地址 (手机号或邮箱)
     */
    private String target;

    /**
     * 验证码 (从 Redis 校验)
     */
    @NotBlank(message = "验证码不能为空")
    @Size(min = 6, max = 6, message = "验证码必须为6位")
    private String code;

    /**
     * 类型标识
     * 取值示例: "phone" (手机), "email" (邮箱)
     */
    private String type;
}
