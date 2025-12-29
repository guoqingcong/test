package com.example.demo.config;

import cn.hutool.json.JSONObject;
import cn.hutool.jwt.JWTUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class TokenInterceptor implements HandlerInterceptor {
    @Autowired
    private JwtConfig jwtConfig;

//    @Override
//    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
//        String uri = request.getRequestURI();
//        String token = request.getHeader("Authorization");
//
//        // 1. 处理 Token (提取 Bearer 后的内容)
//        String rawToken = null;
//        if (token != null && token.startsWith("Bearer ")) {
//            rawToken = token.substring(7);
//        }
//
//        // 2. 尝试校验并解析 Token
//        boolean isValid = false;
//        Object uid = null;
//        Object role = null;
//
//        if (rawToken != null) {
//            try {
//                if (JWTUtil.verify(rawToken, jwtConfig.getSecret().getBytes())) {
//
//                    JSONObject payloads = JWTUtil.parseToken(rawToken).getPayloads();
//                    System.out.println("JWT全部负载内容: " + payloads);
//                    uid = JWTUtil.parseToken(rawToken).getPayload("uid");
//                    role = JWTUtil.parseToken(rawToken).getPayload("role");
//                    isValid = true;
//                }
//            } catch (Exception e) {
//                // Token 解析失败，保持 isValid 为 false
//            }
//        }
//
//
//
//        // 3. 分路径逻辑处理
//
//        // 情况 A: 后台接口 (/admin/**) -> 必须强校验
//        if (uri.startsWith("/admin")) {
//            if (isValid && "admin".equals(String.valueOf(role))) {
//                request.setAttribute("uid", Long.valueOf(uid.toString()));
//                return true;
//            }
//            response.setStatus(403); // 无权限或未登录
//            return false;
//        }
//
//
//        // 情况 B: 客户端接口 (/api/client/**) -> 软校验
//        // 即使没有 Token 也要放行，让 Controller 处理游客逻辑
//        if (uri.startsWith("/api/client")) {
//            if (isValid && uid != null) {
//                // 如果 Token 有效，存入 uid，Controller 里的 @RequestAttribute 就能拿到值
//                request.setAttribute("uid", Long.valueOf(uid.toString()));
////                System.out.println("已成功设置RequestAttribute: uid = " + uid);
//            }
//            // 无论 Token 是否有效都放行
//            return true;
//        }
//
//
//        // 情况 C: 其他路径 (如登录/注册) -> 根据 WebMvcConfigurer 的配置决定
//        return true;
//    }


@Override
public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
    String uri = request.getRequestURI();
    System.out.println(">>> [拦截器] 正在处理请求: " + uri);

    // 1. 获取 Header
    String token = request.getHeader("Authorization");
    if (token == null) {
        System.err.println(">>> [拦截器] 警告: 请求头中没有 Authorization!");
        return true; // 继续放行，但没有 UID
    }

    if (token.startsWith("Bearer ")) {
        String rawToken = token.substring(7);
        try {
            // 2. 校验密钥是否注入成功
            if (jwtConfig == null || jwtConfig.getSecret() == null) {
                System.err.println(">>> [拦截器] 致命错误: jwtConfig 未能成功注入！");
                return true;
            }

            // 3. 校验并解析
            if (JWTUtil.verify(rawToken, jwtConfig.getSecret().getBytes())) {
                Object uid = JWTUtil.parseToken(rawToken).getPayload("uid");
                System.out.println(">>> [拦截器] 解析成功! UID = " + uid);

                if (uid != null) {
                    request.setAttribute("uid", Long.valueOf(uid.toString()));
                }
            } else {
                System.err.println(">>> [拦截器] Token 校验失败 (签名不一致)");
            }
        } catch (Exception e) {
            System.err.println(">>> [拦截器] 解析发生异常: " + e.getMessage());
        }
    }
    return true;
}
}