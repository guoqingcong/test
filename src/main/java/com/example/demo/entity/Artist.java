package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("music_artist")
public class Artist {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String avatar;
    private String region;
    private String description;

    // 自动填充时间
    @TableField(fill = FieldFill.INSERT)
    // 指定格式和时区
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;

    /**
     * 🔥 新增：统计该歌手名下的歌曲数量 (非数据库字段)
     */
    @TableField(exist = false)
    private Long songCount;
}