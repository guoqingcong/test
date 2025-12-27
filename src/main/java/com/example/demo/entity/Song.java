package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@TableName(value = "music_song", autoResultMap = true)
public class Song {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
//    private Long artistId;
//    private String artistName;
// 冗余字段：用于快速展示
//private Long albumId;
//    private String albumName;
    private String cover;
    private String url;
    private String lyrics;
    private Integer duration;
    private Long playCount;

    // 0:待审核 1:已发布 2:已下架 3:驳回
    private Integer status;
    private String remark;

    // 自动填充时间
    @TableField(fill = FieldFill.INSERT)
    // 指定格式和时区
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;


    /**
     * 接收前端传来的多个歌手ID (不直接存 music_song 表)
     */
    @TableField(exist = false)
    private List<Long> artistIds;


    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<Long> artistId;

    // 类型改为 List<String>，并指定 TypeHandler
    // 数据库存: ["周杰伦", "AC/DC"]  <-->  Java: List<String>
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> artistName;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<Long> albumId;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> albumName;

    // 用于返回给前端回显 (包含 ID 和 Name 的完整对象)
    @TableField(exist = false)
    private List<Artist> artists;


    /**
     * 歌曲标签
     * 存储格式: {"语种": ["华语"], "风格": ["流行", "R&B"]}
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private Map<String, List<String>> tags;


    // 真正的多对多关系：通过 Mapper 批量填充或中间表查询
    @TableField(exist = false)
    private List<Long> albumIds;
}
