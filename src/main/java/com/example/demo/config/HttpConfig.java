package com.example.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class HttpConfig {

    // 配置RestTemplate Bean，用于调用Flask接口
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}