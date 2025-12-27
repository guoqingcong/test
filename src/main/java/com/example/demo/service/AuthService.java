package com.example.demo.service;

import com.example.demo.service.dto.LoginDTO;
import com.example.demo.service.dto.RegisterDTO;
import com.example.demo.service.dto.ResetPasswordDTO;

public interface AuthService {
    // 发送验证码
    void sendCode(String target , String type);

    // 注册
    void register(RegisterDTO dto);

    // 登录，返回Token
    String login(LoginDTO dto);

    // 忘记密码
    void resetPassword(ResetPasswordDTO dto);
}