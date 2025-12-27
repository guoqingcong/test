package com.example.demo;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
// 🔥 扫描 DAO/Mapper 接口所在的包，防止报 "Invalid bound statement (not found)" 错误
@MapperScan("com.example.demo.dao")
@EnableAsync // 🔥 开启异步支持
@EnableScheduling
public class DemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
        System.out.println("(♥◠‿◠)ﾉﾞ  Melody Music 后端启动成功   ლ(´ڡ`ლ)ﾞ");
    }
}