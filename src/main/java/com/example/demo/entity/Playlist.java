package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 用户歌单实体类
 * 对应数据库表：music_playlist
 * @author 开发者
 */
@Data
@TableName(value = "music_playlist",autoResultMap = true) // 关联数据库表名
public class Playlist implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 歌单ID（主键，自增）
     */
    @TableId(type = IdType.AUTO) // 主键策略：自增
    private Long id;

    /**
     * 创建人ID（关联用户表主键）
     */
    @TableField("user_id") // 映射数据库字段名（若属性名与字段名一致可省略）
    private Long userId;

    @TableField("play_count")
    private Long playCount; // 新增字段

    /**
     * 歌单标题
     */
    @TableField("title")
    private String title;

    /**
     * 歌单封面URL
     */
    @TableField("cover")
    private String cover;

    /**
     * 歌单简介
     */
    @TableField("description")
    private String description;

    @TableField(exist=false)
    private Long songCount;

    /**
     * 创建时间（默认当前时间）
     */
    @TableField(fill = FieldFill.INSERT) // 插入时自动填充
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /**
     * 标签数据
     * 存入结构: { "语种": ["华语"], "风格": ["流行", "摇滚"] }
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private Map<String, List<String>> tags;

    /**
     * 是否公开 (1:公开, 0:私有)
     * 对应数据库的 tinyint(1)
     */
    @TableField("is_public")
    private Integer isPublic;

    @TableField(exist = false)
    private String userName;




}