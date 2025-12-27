package com.example.demo.service.dto;

import lombok.Data;

@Data
public class LogQueryDTO {
    private String adminName; // 按操作人搜
    private String module;    // 按模块搜
    private Integer page = 1;
    private Integer size = 10;
}