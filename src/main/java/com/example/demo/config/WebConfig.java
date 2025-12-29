package com.example.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    // 1. 将拦截器注册为 Bean (可选，也可以直接 new)
    @Bean
    public TokenInterceptor tokenInterceptor() {
        return new TokenInterceptor();
    }

    // 2. 配置拦截规则
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(tokenInterceptor())
                // 拦截所有路径
                .addPathPatterns("/**")
                // 排除不需要登录的路径 (白名单)
                .excludePathPatterns(
                        // 只排除不需要登录的接口：
                        "/auth/login",
                        "/auth/register",
                        "/auth/send-code",
                        "/auth/reset-password", // 如果有重置密码

                        // 管理员登录相关
                        "/admin/auth/login",
                        "/admin/auth/create-test",
//                        "/admin/album",
//                        "/admin/album/**",

                        // 公共资源
                        "/common/upload",
                        "/files/**",
                        "/error"

                        // C端不需要登录的接口
//                        "/api/client/home"
//                        "/api/client/song/**", // 注意：如果详情页需要判断是否收藏，这里可能也要调整，暂且放行
//                        "/api/client/songs",
//                        "/api/client/songs/rank" // 将排行榜接口加入白名单
                );
    }

    // 3. 配置静态资源映射 (文件上传回显的关键)
//    @Override
//    public void addResourceHandlers(ResourceHandlerRegistry registry) {
//        // 获取项目根目录
//        String projectPath = System.getProperty("user.dir");
//
//        // 将 URL 请求 /files/** 映射到本地文件系统 uploads 目录
//        registry.addResourceHandler("/files/**")
//                .addResourceLocations("file:" + projectPath + "/uploads/");
//    }
}