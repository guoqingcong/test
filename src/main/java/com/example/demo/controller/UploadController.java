package com.example.demo.controller;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.lang.UUID;
import com.example.demo.service.FileService;
import com.example.demo.service.dto.FileUploadResult;
import com.example.demo.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/common")
public class UploadController {

    @Autowired
    private FileService fileService;

    /**
     * 通用上传接口 (支持传参)
     */
    @PostMapping("/upload")
    public Result<FileUploadResult> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "category", defaultValue = "common") String category,
            @RequestParam(value = "artist", required = false) String artist,
            @RequestParam(value = "album", required = false) String album,
            @RequestParam(value = "name", required = false) String name
    ) throws IOException {

        // 调用修改后的 Service
        FileUploadResult result = fileService.uploadStructured(file, category, artist, album, name);

        return Result.success(result);
    }
}