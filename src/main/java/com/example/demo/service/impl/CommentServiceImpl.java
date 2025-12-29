package com.example.demo.service.impl;

//import com.baomidou.mybatisplus.core.metadata.IPage;
//import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.demo.entity.Comment;
import com.example.demo.repository.CommentRepository;
import com.example.demo.service.CommentService;
import com.example.demo.service.ContentAuditService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
//import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;


import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * 评论业务层实现类
 * 核心：Redis 点赞逻辑 + MongoDB 故障降级 + 点赞状态回显 + 子回复填充
 */
@Slf4j
@Service
public class CommentServiceImpl implements CommentService {

    // === Redis 配置常量 ===
    private static final String LIKE_KEY_PREFIX = "comment:likes:"; // Redis 点赞集合前缀
    private static final String DIRTY_KEY = "comment:dirty_ids"; // 待同步评论ID集合

    // === 依赖注入 ===
    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private ContentAuditService contentAuditService;


    // === 原有方法：保存评论（无需修改） ===
    @Override
    public void saveComment(Comment comment) {
        // 1. 先调用新Impl类的审核方法，检查是否违禁
        boolean isSensitive = contentAuditService.isSensitiveContent(comment.getContent());
        if (isSensitive) {
            throw new RuntimeException("评论包含敏感内容，请文明发言");
        }

        // 2. 原有评论保存逻辑（不变）
        if (comment.getCreateTime() == null) {
            comment.setCreateTime(LocalDateTime.now());
        }
        if (comment.getParentId() != null && !comment.getParentId().isEmpty()) {
            mongoTemplate.updateFirst(
                    Query.query(Criteria.where("_id").is(comment.getParentId())),
                    new Update().inc("replyCount", 1),
                    Comment.class
            );
        }
        commentRepository.save(comment);
    }

    // === 核心融合：查询评论列表 + Redis 状态回显（含降级） + 子回复填充 ===
    @Override
    public Map<String, Object> getCommentList(String type, String targetId, int page, int size, Long currentUserId) {
        Map<String, Object> res = new HashMap<>();

//        // 1. 分页查询主评论（无父评论的评论）
//        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createTime"));
//        Page<Comment> mainPage = commentRepository.findByTypeAndTargetIdAndParentIdIsNull(type, targetId, pageable);
//        List<Comment> mainList = mainPage.getCurrent();

        // 1. 明确使用 Spring Data 的 Pageable
        org.springframework.data.domain.Pageable pageable =
                org.springframework.data.util.CastUtils.cast(
                        org.springframework.data.domain.PageRequest.of(page - 1, size,
                                org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createTime"))
                );

        // 2. 这里的返回值必须明确是 org.springframework.data.domain.Page
        org.springframework.data.domain.Page<Comment> mainPage =
                commentRepository.findByTypeAndTargetIdAndParentIdIsNull(type, targetId, pageable);

        // 🔥 此时 getContent() 就能正常解析了，因为它是 Spring Data Page 的方法
        List<Comment> mainList = mainPage.getContent();

        // 若主评论为空，直接返回空结果
        if (mainList.isEmpty()) {
            res.put("hotComments", new ArrayList<>());
            res.put("latestComments", new ArrayList<>());
            res.put("total", 0);
            res.put("totalPages", 0);
            return res;
        }

        // 2. 批量获取所有主评论ID（一次性收集，避免循环查库）
        List<String> mainIds = mainList.stream()
                .map(Comment::getId)
                .collect(Collectors.toList());

        // 3. 一次性查询所有相关子评论（1次查询替代N次查询，核心优化）
        Query replyQuery = Query.query(Criteria.where("parentId").in(mainIds))
                .with(Sort.by(Sort.Direction.ASC, "createTime")); // 按创建时间正序
        List<Comment> allReplies = mongoTemplate.find(replyQuery, Comment.class);

        // 4. 内存中按parentId分组子评论（O(n)复杂度，高效匹配）
        Map<String, List<Comment>> replyMap = allReplies.stream()
                .collect(Collectors.groupingBy(Comment::getParentId));

        // 5. 同时查询热评（点赞前5主评论）
        List<Comment> hotComments = commentRepository.findTop5ByTypeAndTargetIdAndParentIdIsNullOrderByLikeCountDesc(type, targetId);

        // 6. 标注主评论+子评论的点赞状态，装载子回复
        // 处理最新主评论
        this.fillCommentRepliesAndLikes(mainList, replyMap, currentUserId);
        // 处理热评
        this.fillCommentRepliesAndLikes(hotComments, replyMap, currentUserId);

        // 7. 封装返回结果
        res.put("hotComments", hotComments);
        res.put("latestComments", mainList);
        res.put("total", mainPage.getTotalElements());
        res.put("totalPages", mainPage.getTotalPages());

        return res;
    }

    // === 辅助方法：批量装载子回复 + 标注点赞状态 ===
    private void fillCommentRepliesAndLikes(List<Comment> commentList, Map<String, List<Comment>> replyMap, Long uid) {
        if (commentList == null || commentList.isEmpty()) {
            return;
        }

        for (Comment c : commentList) {
            // 装载子回复（无则返回空列表，限制最多3条子回复）
            List<Comment> targetReplies = replyMap.getOrDefault(c.getId(), new ArrayList<>());
            if (targetReplies.size() > 3) {
                targetReplies = targetReplies.subList(0, 3); // 限制数量，优化性能
            }
            c.setTopReplies(targetReplies);

            // 标注主评论点赞状态和实时点赞数
            this.markIsLikedAndCountWithRedis(c, uid);

            // 标注子评论点赞状态和实时点赞数
            if (!targetReplies.isEmpty()) {
                targetReplies.forEach(reply -> this.markIsLikedAndCountWithRedis(reply, uid));
            }
        }
    }



    // === 核心新增：统一填充回复 + 标注点赞状态（复用性强） ===
    private void fillAndMark(List<Comment> commentList, Long uid) {
        // 空判断：避免空指针异常
        if (commentList == null || commentList.isEmpty()) {
            return;
        }

        for (Comment c : commentList) {
            // 1. 填充子回复（取前3条，按创建时间正序）
            List<Comment> replies = mongoTemplate.find(
                    Query.query(Criteria.where("parentId").is(c.getId()))
                            .with(Sort.by(Sort.Direction.ASC, "createTime"))
                            .limit(3), // 限制返回3条子回复，优化性能
                    Comment.class
            );
            c.setTopReplies(replies); // 赋值给子回复列表字段

            // 2. 标注当前评论的点赞状态和实时点赞数（Redis 优先）
            this.markIsLikedAndCountWithRedis(c, uid);

            // 3. 递归标注子回复的点赞状态和实时点赞数
            if (replies != null && !replies.isEmpty()) {
                replies.forEach(reply -> this.markIsLikedAndCountWithRedis(reply, uid));
            }
        }
    }

    // === 核心新增：Redis 标注点赞状态 + 实时点赞数（弥补定时同步时间差） ===
    private void markIsLikedAndCountWithRedis(Comment c, Long uid) {
        if (c == null) {
            return;
        }

        String key = LIKE_KEY_PREFIX + c.getId();
        try {
            // 1. 标注当前用户是否点赞（仅当用户已登录时）
            if (uid != null) {
                Boolean isMember = redisTemplate.opsForSet().isMember(key, uid);
                c.setLiked(Boolean.TRUE.equals(isMember));
            }

            // 2. 从 Redis 获取实时点赞数，覆盖 MongoDB 中的旧数据（解决定时同步延迟问题）
            Long realCount = redisTemplate.opsForSet().size(key);
            if (realCount != null) {
                c.setLikeCount(realCount.intValue());
            }
        } catch (Exception e) {
            // Redis 故障：降级处理（使用 MongoDB 中的点赞数，不标注点赞状态）
            log.error("Redis 故障，无法标注点赞状态和获取实时点赞数，commentId={}", c.getId(), e);
            // 若需要，可在此处调用 MongoDB 逻辑标注点赞状态（可选）
            if (uid != null) {
                Query likeQuery = Query.query(Criteria.where("commentId").is(c.getId()).and("userId").is(uid));
                c.setLiked(mongoTemplate.exists(likeQuery, "comment_likes"));
            }
        }
    }

    // === 原有方法：删除评论（无需修改，兼容 Redis 点赞数） ===
    @Override
    public String deleteComment(String id, Long uid) {
        Optional<Comment> commentOptional = commentRepository.findById(id);
        if (commentOptional.isEmpty()) {
            return "评论不存在";
        }
        Comment comment = commentOptional.get();

        if (!comment.getUserId().equals(uid)) {
            return "无权删除他人评论";
        }

        // 1. 删除 MongoDB 评论
        commentRepository.deleteById(id);

        // 2. 删除 Redis 点赞集合（若存在）
        try {
            String likeKey = LIKE_KEY_PREFIX + id;
            redisTemplate.delete(likeKey);
            // 从待同步集合中移除
            redisTemplate.opsForSet().remove(DIRTY_KEY, id);
        } catch (Exception e) {
            log.error("Redis 故障：删除评论点赞集合失败，commentId={}", id, e);
            // 不影响核心业务，仅打印日志
        }

        // 3. 扣减顶层主评论回复数
        if (comment.getParentId() != null && !comment.getParentId().isEmpty()) {
            mongoTemplate.updateFirst(
                    Query.query(Criteria.where("_id").is(comment.getParentId())),
                    new Update().inc("replyCount", -1),
                    Comment.class
            );
        }

        return "删除成功";
    }

    // === 核心：Redis 点赞切换（含故障降级到 MongoDB 原逻辑） ===
    @Override
    public boolean toggleLike(String commentId, Long userId) {
        // 优先使用 Redis 实现点赞切换
        try {
            String likeKey = LIKE_KEY_PREFIX + commentId;

            // 1. 判断用户是否已点赞（Redis Set 去重）
            Boolean isMember = redisTemplate.opsForSet().isMember(likeKey, userId);
            boolean finalLikedStatus;

            if (Boolean.TRUE.equals(isMember)) {
                // 已点赞 -> 取消点赞：从 Redis 集合中移除用户ID
                redisTemplate.opsForSet().remove(likeKey, userId);
                finalLikedStatus = false; // 最终状态：未点赞
            } else {
                // 未点赞 -> 确认点赞：添加用户ID到 Redis 集合
                redisTemplate.opsForSet().add(likeKey, userId);
                finalLikedStatus = true; // 最终状态：已点赞
            }

            // 2. 将评论ID加入待同步集合（标记为脏数据，后续同步到 MongoDB）
            redisTemplate.opsForSet().add(DIRTY_KEY, commentId);

            log.debug("Redis 点赞切换成功，commentId={}, userId={}, finalLikedStatus={}", commentId, userId, finalLikedStatus);
            return finalLikedStatus;
        } catch (Exception e) {
            // Redis 故障：降级到 MongoDB 原逻辑
            log.error("Redis 故障，降级到 MongoDB 点赞逻辑，commentId={}, userId={}", commentId, userId, e);
            return this.toggleLikeWithMongo(commentId, userId);
        }
    }

    @Override
    public IPage<Comment> getReceivedReplies(Long userId, int page, int size) {
        // 1. 设置查询条件：查询 replyToUserId 为当前用户，且不是自言自语的评论
        Query query = new Query(
                Criteria.where("replyToUserId").is(userId)
                        .and("userId").ne(userId)
        );

        // 2. 统计总数 (用于分页)
        long total = mongoTemplate.count(query, Comment.class);

        // 3. 执行分页查询
        query.with(PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createTime")));
        List<Comment> list = mongoTemplate.find(query, Comment.class);

        // 4. 🔥 手动封装成 MyBatis-Plus 的 IPage 实现类
        IPage<Comment> iPage = new Page<>(page, size, total);
        iPage.setRecords(list); // 填入查询到的评论数据

        return iPage;
    }

    // === 兜底方法：MongoDB 原点赞逻辑（Redis 故障时使用） ===
    private boolean toggleLikeWithMongo(String commentId, Long userId) {
        String likeCollectionName = "comment_likes";
        Query likeQuery = Query.query(Criteria.where("commentId").is(commentId).and("userId").is(userId));

        // 1. 判断用户是否已点赞
        boolean hasLiked = mongoTemplate.exists(likeQuery, likeCollectionName);

        if (hasLiked) {
            // 已点赞 -> 取消点赞：删除 MongoDB 点赞记录
            mongoTemplate.remove(likeQuery, likeCollectionName);
            // 扣减点赞数
            mongoTemplate.updateFirst(
                    Query.query(Criteria.where("_id").is(commentId)),
                    new Update().inc("likeCount", -1),
                    Comment.class
            );
            return false;
        } else {
            // 未点赞 -> 确认点赞：插入 MongoDB 点赞记录
            Map<String, Object> likeRecord = new HashMap<>();
            likeRecord.put("commentId", commentId);
            likeRecord.put("userId", userId);
            likeRecord.put("createTime", LocalDateTime.now());
            mongoTemplate.save(likeRecord, likeCollectionName);
            // 增加点赞数
            mongoTemplate.updateFirst(
                    Query.query(Criteria.where("_id").is(commentId)),
                    new Update().inc("likeCount", 1),
                    Comment.class
            );
            return true;
        }
    }

    // === 私有方法：更新点赞数（仅内部使用，兼容 Redis/MongoDB） ===
    private void updateLikeCount(String commentId, int delta) {
        // 优先更新 Redis，Redis 故障时更新 MongoDB
        try {
            String likeKey = LIKE_KEY_PREFIX + commentId;
            if (delta > 0) {
                // 此处无需手动更新，Redis Set size 自动统计
                log.debug("Redis 点赞数自动更新，commentId={}", commentId);
            } else {
                // 取消点赞时，Redis Set 自动移除，size 自动减少
                log.debug("Redis 点赞数自动更新，commentId={}", commentId);
            }
        } catch (Exception e) {
            log.error("Redis 故障，降级更新 MongoDB 点赞数，commentId={}, delta={}", commentId, delta, e);
            // 降级更新 MongoDB
            mongoTemplate.updateFirst(
                    Query.query(Criteria.where("_id").is(commentId)),
                    new Update().inc("likeCount", delta),
                    Comment.class
            );
        }
    }

    // === 私有方法：填充子回复 + 标注点赞状态（Redis 优先，故障降级） ===
    private void fillRepliesAndMarkLike(List<Comment> mainCommentList, Long uid) {
        if (mainCommentList == null || mainCommentList.isEmpty() || uid == null) {
            return;
        }

        for (Comment mainComment : mainCommentList) {
            // 1. 填充子回复
            List<Comment> subReplies = mongoTemplate.find(
                    Query.query(Criteria.where("parentId").is(mainComment.getId()))
                            .with(Sort.by(Sort.Direction.ASC, "createTime"))
                            .limit(5),
                    Comment.class
            );
            mainComment.setTopReplies(subReplies);

            // 2. 标注主评论点赞状态（Redis 优先，故障降级到 MongoDB）
            mainComment.setLiked(this.checkIsLiked(mainComment.getId(), uid));

            // 3. 标注子评论点赞状态（Redis 优先，故障降级到 MongoDB）
            if (subReplies != null && !subReplies.isEmpty()) {
                subReplies.forEach(reply -> reply.setLiked(this.checkIsLiked(reply.getId(), uid)));
            }
        }
    }

    // === 核心：检查是否点赞（Redis 优先，故障降级到 MongoDB） ===
    private boolean checkIsLiked(String commentId, Long uid) {
        // 优先查询 Redis（内存查询，性能极高）
        try {
            String likeKey = LIKE_KEY_PREFIX + commentId;
            // 查询用户是否在 Redis 点赞集合中
            Boolean isMember = redisTemplate.opsForSet().isMember(likeKey, uid);
            // 同步更新评论点赞数为 Redis 实时数据
            Long likeCount = redisTemplate.opsForSet().size(likeKey);
            if (likeCount != null) {
                // 仅更新内存中的点赞数，不持久化（后续定时任务同步到 MongoDB）
                this.updateCommentLikeCountInMemory(commentId, likeCount.intValue());
            }
            return Boolean.TRUE.equals(isMember);
        } catch (Exception e) {
            // Redis 故障：降级查询 MongoDB
            log.error("Redis 故障，降级查询 MongoDB 点赞状态，commentId={}, uid={}", commentId, uid, e);
            Query likeQuery = Query.query(Criteria.where("commentId").is(commentId).and("userId").is(uid));
            return mongoTemplate.exists(likeQuery, "comment_likes");
        }
    }

    // === 私有方法：更新内存中的点赞数（仅用于前端回显，不持久化） ===
    private void updateCommentLikeCountInMemory(String commentId, int count) {
        // 此处无需更新 MongoDB，仅在查询列表时更新内存中的 Comment 对象
        // 点赞数最终通过定时任务从 Redis 同步到 MongoDB
        log.debug("更新评论内存点赞数，commentId={}, count={}", commentId, count);
    }
}