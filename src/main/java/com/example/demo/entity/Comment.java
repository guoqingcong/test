package com.example.demo.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Document(collection = "music_comments") // 对应 MongoDB 的集合
public class Comment {
    @Id
    private String id; // MongoDB 自动生成的字符串 ID

    @Indexed // 建立索引提高查询效率
    private String type; // 资源类型: SONG, ALBUM, ARTIST, PLAYLIST, RANK

    @Indexed
    private String targetId; // 目标资源的 ID

    private Long userId;
    private String nickname;
    private String avatar;

    private String content; // 评论内容
    private LocalDateTime createTime;

    private Integer likeCount = 0; // 点赞数

    private String parentId; // 如果是回复，记录父评论 ID

    // 被回复人的用户ID（记录具体回复的是谁）
    private Long replyToUserId;
    // 被回复人的昵称（冗余字段，无需关联查询，直接回显）
    private String replyToNickname;

    // 冗余设计：存储前几条精彩回复，减少前端二次请求
    private List<Comment> topReplies;
    private Integer replyCount = 0;

    // 瞬时字段：当前登录用户是否点赞（不持久化，状态回显用）
    @Transient
    private boolean isLiked = false;
}