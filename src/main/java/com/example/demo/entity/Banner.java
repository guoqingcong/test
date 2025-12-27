package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("music_banner") // 对应数据库表名
public class Banner {

    @TableId(type = IdType.AUTO) // 主键自增
    private Long id;

    private String title; // 标题

    private String imageUrl; // 图片地址（数据库字段image_url，MyBatis-Plus自动下划线转驼峰）

    private String linkUrl; // 跳转链接（数据库字段link_url）

    private Integer sortOrder; // 排序值（数据库字段sort_order）

    private LocalDateTime createTime; // 创建时间（数据库字段create_time）

    private Integer status; // 1:上架 0:下架
}