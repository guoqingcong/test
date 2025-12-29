package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("sys_user")
public class User {
    @TableId(type = IdType.AUTO)
    private Long id;

    // 核心显示字段
    private String nickname;
    private Integer listenCount;
    private String username;

    // 账号
    private String email;
    private String phone;

    // 密码 (序列化时建议忽略，防止泄露)
    // @JsonIgnore
    private String password;

    // 资料
    private String avatar;
    private Integer gender; // 0女 1男 2保密
    private LocalDate birthday;
    private String intro;

    // 状态
    private Integer status;

    // 逻辑删除 (MyBatis Plus 自动处理)
    @TableLogic
    private Integer isDeleted;

    // 自动填充时间
    @TableField(fill = FieldFill.INSERT)
    // 指定格式和时区
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;
}