package com.example.demo.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.demo.dao.PlayQueueMapper;
import com.example.demo.entity.PlayQueue;
import com.example.demo.service.ClientPlayerService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class ClientPlayerServiceImpl extends ServiceImpl<PlayQueueMapper, PlayQueue> implements ClientPlayerService {


    @Override
    public void syncQueue(Long userId, List<Map<String, Object>> queues, String currentId) {
        if (queues == null || queues.isEmpty()) {
            // 如果前端传空，可能是误操作，暂时不保存，防止清空数据
            // 或者根据业务需求允许清空
            return;
        }

        PlayQueue playQueue = this.getById(userId);

        if (playQueue == null) {
            // 不存在 -> 新增
            playQueue = new PlayQueue();
            playQueue.setUserId(userId);
            playQueue.setQueueData(queues);
            playQueue.setCurrentId(currentId);
            this.save(playQueue);
        } else {
            // 存在 -> 更新
            playQueue.setQueueData(queues);
            playQueue.setCurrentId(currentId);
            this.updateById(playQueue);
        }
    }

    @Override
    public PlayQueue getQueue(Long userId) {
        PlayQueue queue = this.getById(userId);
        if (queue == null) {
            // 查不到时返回 null，不要返回 new 对象，交给前端去处理默认值
            return null;
        }
        return queue;
    }
}
