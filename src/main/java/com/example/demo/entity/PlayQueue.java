package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
@TableName(value = "music_play_queue", autoResultMap = true)
public class PlayQueue {
    @TableId(type = IdType.INPUT)
    private Long userId;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<Map<String, Object>> queueData; // 存具体的队列数组

    private String currentId;
}