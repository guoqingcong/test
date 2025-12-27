package com.example.demo.task;

import com.example.demo.dao.SongMapper;
import com.example.demo.service.SongService;
import com.example.demo.entity.Song;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Set;

//@Component
//public class SyncSongPlayCountTask {
//
//    @Autowired private StringRedisTemplate redisTemplate;
//    @Autowired private SongMapper songMapper;
//
//    // 建议 30-60 分钟同步一次即可，没必要每秒执行 (1000ms 太频繁了)
//    @Scheduled(cron = "0 0/30 * * * ?")
//    public void syncPlayCounts() {
//        String totalRankKey = "song:total_play_rank";
//
//        // 1. 使用 Cursor 遍历 ZSet，避免阻塞 Redis
//        Cursor<ZSetOperations.TypedTuple<String>> cursor = redisTemplate.opsForZSet().scan(
//                totalRankKey,
//                ScanOptions.scanOptions().count(100).build()
//        );
//
//        int count = 0;
//        try {
//            while (cursor.hasNext()) {
//                ZSetOperations.TypedTuple<String> tuple = cursor.next();
//                Long songId = Long.valueOf(tuple.getValue());
//                // ZSet 的 Score 就是该歌曲的总播放量
//                Long totalPlayCount = tuple.getScore().longValue();
//
//                // 2. 直接更新数据库
//                songMapper.updatePlayCount(songId, totalPlayCount);
//                count++;
//            }
//        } finally {
//            // 记得关闭游标
//            try { cursor.close(); } catch (Exception ignored) {}
//        }
//
//        System.out.println("🎵 [定时任务] 已同步 " + count + " 首歌曲的播放量至数据库");
//    }
//}


@Component
public class SyncSongPlayCountTask implements ApplicationListener<ContextClosedEvent> {

    @Autowired private StringRedisTemplate redisTemplate;
    @Autowired private SongMapper songMapper;

    // 正常的定时任务保持不变
    @Scheduled(cron = "0 0/30 * * * ?")
    public void scheduledSync() {
        doSync();
    }

    /**
     * 监听容器关闭事件
     * 该事件触发时，所有的 Bean 依然存活且连接可用
     */
    @Override
    public void onApplicationEvent(ContextClosedEvent event) {
        System.out.println("⚠️ 正在关闭：检测到容器关闭事件，开始最终同步...");
        try {
            doSync();
            System.out.println("✅ 同步成功：Redis 数据已安全写入 MySQL");
        } catch (Exception e) {
            System.err.println("❌ 同步失败：" + e.getMessage());
        }
    }

    /**
     * 提取公共的同步逻辑
     */
    private void doSync() {
        String totalRankKey = "song:total_play_rank";
        // 使用 Scan 避免阻塞
        try (Cursor<ZSetOperations.TypedTuple<String>> cursor = redisTemplate.opsForZSet().scan(
                totalRankKey, ScanOptions.scanOptions().count(100).build())) {

            while (cursor.hasNext()) {
                ZSetOperations.TypedTuple<String> tuple = cursor.next();
                if (tuple != null && tuple.getValue() != null) {
                    Long songId = Long.valueOf(tuple.getValue());
                    Long totalPlayCount = tuple.getScore().longValue();
                    // 原子更新数据库
                    songMapper.updatePlayCount(songId, totalPlayCount);
                }
            }
        } catch (Exception e) {
            System.err.println("同步失败: " + e.getMessage());
        }
    }
}