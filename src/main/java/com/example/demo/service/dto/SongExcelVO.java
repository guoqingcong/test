package com.example.demo.service.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

@Data
public class SongExcelVO {
    @ExcelProperty("歌名")
    private String title;

    @ExcelProperty("歌手") // 这里填名字，后端负责转 ID
    private String artistName;

    @ExcelProperty("专辑")
    private String albumName;

    @ExcelProperty("歌曲链接")
    private String url;

    @ExcelProperty("封面链接")
    private String cover;

    @ExcelProperty("歌词路径") // 填写本地 .lrc 文件路径
    private String lyricsPath;

    @ExcelProperty("语种")
    private String language;

    @ExcelProperty("风格")
    private String style;

    @ExcelProperty("场景")
    private String scene;

    @ExcelProperty("情感")
    private String emotion;

    @ExcelProperty("主题")
    private String theme;
}