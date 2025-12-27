package com.example.demo.service.dto;

import lombok.Data;

// 搜索条件
@Data
public class SongQueryDTO {
    private String keyword; // 搜索歌名或歌手
    private Integer status; // 筛选状态
    private String albumName;
    private Integer page = 1;
    private Integer size = 10;
}
