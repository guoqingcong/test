package com.example.demo.service.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.lang.UUID;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.ssh.JschUtil;
import cn.hutool.extra.ssh.Sftp;
import com.example.demo.service.FileService;
import com.example.demo.service.dto.FileUploadResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;
import org.jaudiotagger.audio.AudioFile;
import org.jaudiotagger.audio.AudioFileIO;

@Service
public class FileServiceImpl implements FileService {

    // 注入配置
    @Value("${remote.upload.host}")
    private String host;
    @Value("${remote.upload.port}")
    private int port;
    @Value("${remote.upload.user}")
    private String user;
    @Value("${remote.upload.password}")
    private String password;
    @Value("${remote.upload.base-path}")
    private String remoteBasePath;
    @Value("${remote.upload.access-url}")
    private String accessUrlPrefix;

    private static final List<String> ALLOWED_EXTENSIONS = Arrays.asList("mp3", "wav", "flac", "ogg", "m4a", "aac", "jpg", "jpeg", "png");

    /**
     * 清洗文件名 (去除 / \ : * ? " < > | 等非法字符)
     */
    private String cleanPath(String name) {
        if (StrUtil.isBlank(name)) return "unknown";
        return name.replaceAll("[^a-zA-Z0-9\\u4e00-\\u9fa5\\.\\-_]", "_");
    }

    /**
     * 生成标准化目录结构字符串 (不生成 File 对象了，生成 String 路径)
     * 例如: "song/周杰伦/范特西/"
     */
    private String generateRelativeDir(String category, String artist, String album) {
        if ("song".equals(category) || "cover".equals(category)) {
            String safeArtist = getCanonicalFolder(artist);
            String safeAlbum = cleanPath(album);
            if (StrUtil.isBlank(safeAlbum)) safeAlbum = "single";
            return category + "/" + safeArtist + "/" + safeAlbum + "/";
        } else if ("avatar".equals(category)) {
            String safeArtist = getCanonicalFolder(artist);
            return category + "/" + safeArtist + "/";
        } else {
            return category + "/" + DateUtil.format(new Date(), "yyyy/MM") + "/";
        }
    }

    /**
     * 🔥 新增辅助方法：标准化歌手目录名
     * 逻辑：分割 -> 清洗 -> 排序 -> 拼接
     * 输入 "林俊杰 / 周杰伦" -> 输出 "周杰伦_林俊杰"
     * 输入 "周杰伦 / 林俊杰" -> 输出 "周杰伦_林俊杰"
     */
    private String getCanonicalFolder(String rawName) {
        if (StrUtil.isBlank(rawName) || "unknown".equals(rawName)) {
            return "unknown";
        }

        // 1. 统一分隔符并分割 (支持 / & 、 _)
        String[] names = rawName
                .replace("、", "/")
                .replace("&", "/")
                .replace("_", "/") // 防止已经有下划线的情况
                .split("/");

        // 2. 流式处理：清洗 -> 去重 -> 排序 -> 拼接
        String canonicalName = Arrays.stream(names)
                .map(String::trim)                 // 去空格
                .map(this::cleanPath)              // 调用现有的清洗非法字符方法
                .filter(StrUtil::isNotBlank)       // 过滤空串
                .distinct()                        // 去重 (防止 "周杰伦/周杰伦")
                .sorted()                          // 🔥 核心：按字典序排序，保证顺序一致
                .collect(Collectors.joining("_")); // 用下划线拼接

        return StrUtil.isBlank(canonicalName) ? "unknown" : canonicalName;
    }

    /**
     * 🔥 核心工具：上传到远程 Linux
     */
    private String uploadToRemote(String relativeDir, String fileName, byte[] fileBytes) {
        Sftp sftp = null;
        try {
            // 1. 建立连接
            sftp = JschUtil.createSftp(host, port, user, password);

            // 2. 拼接目录 /data/music_platform/uploads/song/周杰伦/...
            // 注意：Hutool 的 upload 方法要求目录和文件名分开传
            String fullDir = remoteBasePath + relativeDir;

            // 3. 检查目录是否存在，不存在则创建
            if (!sftp.exist(fullDir)) {
                sftp.mkDirs(fullDir);
            }

            // 4. 🔥🔥🔥 核心修复：使用 upload 方法上传流 🔥🔥🔥
            // 参数：目录路径, 文件名, 输入流
            sftp.upload(fullDir, fileName, new java.io.ByteArrayInputStream(fileBytes));

            String fullPath = fullDir + fileName; // 仅用于打印日志
            System.out.println("🚀 [远程上传成功]: " + fullPath);

            // 5. 返回 Nginx 访问链接
            return accessUrlPrefix + relativeDir + fileName;

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("远程上传失败: " + e.getMessage());
        } finally {
            // 6. 关闭连接
            if (sftp != null) {
                sftp.close();
            }
        }
    }


    /**
     * 🔥 辅助方法：解析音频时长 (秒)
     */
    private Integer getDuration(File file) {
        try {
            // 只有音频文件才解析，图片直接跳过
            String suffix = FileUtil.getSuffix(file.getName()).toLowerCase();
            if (Arrays.asList("jpg", "png", "jpeg", "gif", "bmp").contains(suffix)) {
                return 0;
            }

            // 使用 jaudiotagger 读取时长
            AudioFile audioFile = AudioFileIO.read(file);
            return audioFile.getAudioHeader().getTrackLength();
        } catch (Exception e) {
            // 解析失败（比如文件损坏或格式不支持），默认返回0
            return 0;
        }
    }

    @Override
    public FileUploadResult uploadStructured(MultipartFile file, String category, String artist, String album, String name) throws IOException {
        if (file.isEmpty()) throw new RuntimeException("文件为空");

        // 1. 生成文件名
        String suffix = FileUtil.getSuffix(file.getOriginalFilename()).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(suffix)) throw new RuntimeException("格式不支持");

        String filePrefix = StrUtil.isNotBlank(name) ? cleanPath(name) : cleanPath(FileUtil.mainName(file.getOriginalFilename()));
        String finalFileName = filePrefix + "_" + UUID.fastUUID().toString(true).substring(0, 8) + "." + suffix;

        // 2. 生成相对目录
        String relativeDir = generateRelativeDir(category, artist, album);

        // 🔥🔥🔥 核心修改：为了计算时长，必须先存为本地临时文件 🔥🔥🔥
        // 因为 jaudiotagger 只能读取 File 对象，不能读取 MultipartFile 流
        File tempFile = File.createTempFile("music_upload_", "." + suffix);
        try {
            file.transferTo(tempFile);

            // 3. 计算时长
            Integer duration = getDuration(tempFile);

            // 4. 执行远程上传 (读取临时文件的字节)
            String webUrl = uploadToRemote(relativeDir, finalFileName, FileUtil.readBytes(tempFile));

            // 5. 返回复合结果
            return new FileUploadResult(webUrl, duration);

        } finally {
            // 6. 务必删除临时文件
            FileUtil.del(tempFile);
        }
    }

    @Override
    public FileUploadResult importLocalFile(String localPath, String category, String artist, String album, String name) {
        // 1. 基础校验：如果是空或网络链接，时长无法计算(设为0)
        if (StrUtil.isBlank(localPath) || localPath.startsWith("http")) {
            return new FileUploadResult(localPath, 0);
        }

        File srcFile = new File(localPath);
        if (!srcFile.exists()) {
            System.err.println("❌ [文件不存在]: " + localPath);
            return null;
        }

        try {
            // 2. 生成文件名
            String suffix = FileUtil.getSuffix(srcFile.getName()).toLowerCase();
            String filePrefix = StrUtil.isNotBlank(name) ? cleanPath(name) : cleanPath(FileUtil.mainName(srcFile.getName()));
            String finalFileName = filePrefix + "_" + UUID.fastUUID().toString(true).substring(0, 8) + "." + suffix;

            // 3. 生成相对目录
            String relativeDir = generateRelativeDir(category, artist, album);

            // 4. 🔥 计算时长 (直接读源文件) 🔥
            Integer duration = getDuration(srcFile);

            // 5. 执行远程上传
            String webUrl = uploadToRemote(relativeDir, finalFileName, FileUtil.readBytes(srcFile));

            // 6. 返回结果
            return new FileUploadResult(webUrl, duration);

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}