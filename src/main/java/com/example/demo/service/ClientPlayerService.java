package com.example.demo.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.demo.entity.PlayQueue;

import java.util.List;
import java.util.Map;

public interface ClientPlayerService extends IService<PlayQueue> {
    // 获取队列
    PlayQueue getQueue(Long userId);
    // 同步队列
    void syncQueue(Long userId,     List<Map<String, Object>> queues, String currentId);
}