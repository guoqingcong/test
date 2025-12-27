package com.example.demo.service.dto;
import lombok.Data;

@Data
public class BannerQueryDTO {
    private String title;   // 按标题搜
    private Integer status; // 按状态搜
    // 轮播图通常数量不多，其实不分页也可以，但为了统一规范，还是加上分页
    private Integer page = 1;
    private Integer size = 10;
}