package com.example.demo.service;

import com.example.demo.service.dto.FileUploadResult;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;

public interface FileService {

    /**
     * 基础上传 (仅文件) - 用于头像等不需归档的文件
     */
//    String upload(MultipartFile file) throws IOException;

//    int getDuration(File file);

    /**
     * 🔥 结构化上传 (带元数据) - 用于歌曲/封面
     * @param file 文件
     * @param category 类别 (song/cover)
     * @param artist 歌手名
     * @param album 专辑名
     * @param name 业务名称 (如歌名、歌手名)，用于重命名文件
     */
    FileUploadResult uploadStructured(MultipartFile file, String category, String artist, String album, String name) throws IOException;
    /**
     * 处理本地文件导入
     * @param localPath 本地绝对路径 (D:\...)
     * @param category  分类 (song/cover)
     * @param artist    歌手 (用于建文件夹)
     * @param album     专辑 (用于建文件夹)
     * @param name      业务名称 (如歌名)，用于重命名文件
     */
    FileUploadResult importLocalFile(String localPath, String category, String artist, String album, String name);
}