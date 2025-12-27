package com.example.demo.service.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

@Data
public class ArtistExcelVO {
    @ExcelProperty("歌手ID")
    private Long id;

    @ExcelProperty("歌手名")
    private String name;

    @ExcelProperty("地区")
    private String region;

    @ExcelProperty("简介")
    private String description;

    @ExcelProperty("头像路径") // 支持 D:\... 或 http://...
    private String avatar;
}