//package com.example.demo.task;
//
//import com.example.demo.entity.Song;
//import com.example.demo.service.SongService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.data.redis.core.StringRedisTemplate;
//import org.springframework.scheduling.annotation.Scheduled;
//import org.springframework.stereotype.Component;
//import java.util.Set;
//
//@Component
//public class SyncTask {
//
//    @Autowired
//    private StringRedisTemplate redisTemplate;
//    @Autowired private SongService songService;
//
//    // 每 10 分钟执行一次同步
//    @Scheduled(fixedRate = 60)
//    public void syncPlayCounts() {
//        Set<String> keys = redisTemplate.keys("song:playcount:*");
//        if (keys == null || keys.isEmpty()) return;
//
//        for (String key : keys) {
//            String songIdStr = key.replace("song:playcount:", "");
//            Long songId = Long.parseLong(songIdStr);
//            String countStr = redisTemplate.opsForValue().get(key);
//
//            if (countStr != null) {
//                Long redisCount = Long.parseLong(countStr);
//
//                // 更新 MySQL (这里可以优化为批量更新)
//                Song song = new Song();
//                song.setId(songId);
//                song.setPlayCount(redisCount); // 此时数据库里的 play_count 可能会稍微滞后，但没关系
//                songService.updateById(song);
//            }
//        }
//        System.out.println("✅ [定时任务] 播放量已同步至 MySQL");
//    }
//}