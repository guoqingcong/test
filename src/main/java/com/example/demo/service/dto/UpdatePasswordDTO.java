package com.example.demo.service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 修改密码 DTO
 */
@Data
public class UpdatePasswordDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 原密码 (用于后端 checkpw 校验)
     */
    private String oldPassword;

    /**
     * 新密码 (需满足 8-16 位及复杂度要求)
     */
    @NotBlank(message = "密码不能为空")
    // 长度校验由注解处理，复杂度校验由Service处理
    @Size(min = 8, max = 16, message = "密码长度需在8-16位之间")
    private String newPassword;
}
