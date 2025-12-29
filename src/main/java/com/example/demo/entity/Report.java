package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_report") // 对应数据库表名
public class Report {

    @TableId(type = IdType.AUTO) // 主键自增
    private Long id;

    private Long reporterId; // 举报人ID（数据库字段reporter_id）

    private String reporterName; // 举报人昵称（数据库字段reporter_name）

    private String targetId; // 被举报对象ID（数据库字段target_id）

    private Integer type; // 举报类型：0-歌曲，1-用户，2-评论（数据库字段type）

    private String reason; // 举报理由（数据库字段reason）

    private String description; // 详细描述（数据库字段description）

    private Integer status; // 处理状态：0-待处理，1-已处理，2-已驳回（数据库字段status）

    private String handleRemark; // 处理备注（数据库字段handle_remark）

    private LocalDateTime createTime; // 创建时间（数据库字段create_time）

    private LocalDateTime handleTime; // 处理时间（数据库字段handle_time）
}