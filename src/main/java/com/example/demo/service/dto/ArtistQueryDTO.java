package com.example.demo.service.dto;

import lombok.Data;

@Data
public class ArtistQueryDTO {
    private String name; // 搜索歌手名
    private Integer page = 1;
    private String region;
    private Integer size = 10;
}