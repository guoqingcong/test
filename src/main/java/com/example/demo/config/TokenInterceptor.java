package com.example.demo.config;

import cn.hutool.jwt.JWTUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.servlet.HandlerInterceptor;

public class TokenInterceptor implements HandlerInterceptor {
    @Autowired
    private JwtConfig jwtConfig;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 1. 从 Header 获取 Token
        String token = request.getHeader("Authorization");


        // 2. 简单的格式校验 (Bearer xxx)
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7); // 去掉 "Bearer "

            // 3. 校验 Token 签名 (密钥要和生成时一致)
            // 建议密钥写在配置文件里，这里为了演示直接硬编码
            if (JWTUtil.verify(token, jwtConfig.getSecret().getBytes())) {
                // 4. 解析 Token 里的 uid
                Object uid = JWTUtil.parseToken(token).getPayload("uid");
                Object role = JWTUtil.parseToken(token).getPayload("role"); // 获取角色


                // 如果是访问后台接口 (/admin/**)，必须要求 role 是 admin
                String uri = request.getRequestURI();
                if (uri.startsWith("/admin") && !"admin".equals(role.toString())) {
                    System.out.println(role);
                    // 是真用户，但权限不足
                    response.setStatus(403); // Forbidden
                    return false;
                }

                // 5. 将 uid 存入 Request 域，方便 Controller 通过 @RequestAttribute 获取
                if (uid != null) {
                    request.setAttribute("uid", Long.valueOf(uid.toString()));
                    return true; // 放行
                }
            }
        }

        // 6. 校验失败，返回 401 状态码
        response.setStatus(401);
        return false; // 拦截
    }
}