package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName(value = "music_album", autoResultMap = true)
public class Album {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String cover;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> artistName;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<Long> artistId;

    private LocalDate releaseDate;
    private String description;
    private LocalDateTime createTime;
}
