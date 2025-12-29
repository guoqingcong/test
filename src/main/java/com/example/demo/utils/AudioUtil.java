package com.example.demo.utils;


import java.io.File;

import ws.schild.jave.MultimediaObject;
import ws.schild.jave.info.MultimediaInfo;
import java.io.File;

public class AudioUtil {
    /**
     * 获取音视频时长（秒）
     * 支持格式：MP3, WAV, MP4, FLAC, M4A 等
     */
    public static Integer getDuration(File file) {
        if (file == null || !file.exists()) {
            return 0;
        }
        try {
            MultimediaObject instance = new MultimediaObject(file);
            MultimediaInfo info = instance.getInfo();
            // info.getDuration() 返回的是毫秒 (ms)
            long durationMillis = info.getDuration();
            return (int) (durationMillis / 1000);
        } catch (Exception e) {
            System.err.println("❌ JAVE2 解析时长失败: " + file.getAbsolutePath());
            e.printStackTrace();
            return 0;
        }
    }
}