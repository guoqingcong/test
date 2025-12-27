package com.example.demo.service.dto;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class FileUploadResult {
    private String url;      // 访问地址
    private Integer duration; // 时长(秒)，如果是图片则为0
    // 以后还可以加 size, originalName 等
}
