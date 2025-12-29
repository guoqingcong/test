package com.example.demo.service.dto;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("music_listen_log")
public class ListenLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long songId;
    private String ip;
    private LocalDateTime playTime;

    // 方便快捷创建对象的构造方法
    public ListenLog(Long userId, Long songId, String ip) {
        this.userId = userId;
        this.songId = songId;
        this.ip = ip;
        this.playTime = LocalDateTime.now();
    }
}
