package com.example.demo.task;

import com.example.demo.entity.Comment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.Set;

/**
 * 评论点赞数据同步任务
 * 1. 定时将 Redis 点赞数据同步到 MongoDB
 * 2. 监听容器关闭事件，执行最后一次同步（替代 @PreDestroy，解决注解无法解析问题）
 */
@Slf4j
@Component
@EnableScheduling // 开启定时任务
public class CommentSyncTask implements ApplicationListener<ContextClosedEvent> { // 实现容器关闭事件监听

    // === Redis 配置常量 ===
    private static final String LIKE_KEY_PREFIX = "comment:likes:";
    private static final String DIRTY_KEY = "comment:dirty_ids";

    // === 依赖注入 ===
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private MongoTemplate mongoTemplate;

    /**
     * 定时任务：每 1 分钟同步一次 Redis 点赞数到 MongoDB
     * cron 表达式：0 0/1 * * * ? （每1分钟执行一次，整点/1分/2分...）
     */
    @Scheduled(cron = "0 0/1 * * * ?")
    public void syncLikesToMongo() {
        this.doSync();
    }

    /**
     * 核心同步逻辑（抽取为私有方法，复用定时任务和容器关闭事件）
     */
    private void doSync() {
        try {
            // 1. 获取所有待同步的评论ID（脏数据）
            Set<Object> dirtyCommentIds = redisTemplate.opsForSet().members(DIRTY_KEY);
            if (CollectionUtils.isEmpty(dirtyCommentIds)) {
                log.debug("无待同步的点赞数据，跳过本次同步");
                return;
            }

            log.info("开始同步点赞数据，共 {} 条评论待同步", dirtyCommentIds.size());

            // 2. 遍历待同步评论ID，逐个同步 Redis 点赞数到 MongoDB
            for (Object idObj : dirtyCommentIds) {
                String commentId = (String) idObj;
                String likeKey = LIKE_KEY_PREFIX + commentId;

                // 2.1 获取 Redis 中的实时点赞总数（Set 集合大小即为点赞数）
                Long redisLikeCount = redisTemplate.opsForSet().size(likeKey);
                int finalCount = redisLikeCount != null ? redisLikeCount.intValue() : 0;

                // 2.2 更新 MongoDB 中的点赞数
                mongoTemplate.updateFirst(
                        Query.query(Criteria.where("_id").is(commentId)),
                        Update.update("likeCount", finalCount),
                        Comment.class
                );

                log.debug("同步点赞数据成功，commentId={}, 同步点赞数={}", commentId, finalCount);
            }

            // 3. 同步完成后，清空待同步集合（避免重复同步）
            redisTemplate.delete(DIRTY_KEY);
            log.info("点赞数据同步完成，共更新 {} 条评论", dirtyCommentIds.size());

        } catch (Exception e) {
            log.error("点赞数据同步失败", e);
            // 同步失败不影响核心业务，仅打印日志，下次定时任务会重试
        }
    }

    /**
     * 监听容器关闭事件（替代 @PreDestroy）
     * 容器关闭时触发，此时所有 Bean 仍存活、连接可用，可安全执行数据同步
     * @param event 容器关闭事件
     */
    @Override
    public void onApplicationEvent(ContextClosedEvent event) {
        System.out.println("⚠️ 正在关闭：检测到容器关闭事件，开始Redis点赞数据最终同步...");
        try {
            this.doSync(); // 执行核心同步逻辑
            System.out.println("✅ 同步成功：Redis 点赞数据已安全写入 MongoDB");
        } catch (Exception e) {
            System.err.println("❌ 同步失败：" + e.getMessage());
            log.error("容器关闭时，Redis 点赞数据同步失败", e); // 同时记录日志
        }
    }
}