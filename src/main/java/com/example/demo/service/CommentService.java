package com.example.demo.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.demo.entity.Comment;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.metadata.IPage;

import java.util.Map;

/**
 * 评论业务层接口（仅定义方法，具体逻辑在Impl中实现）
 */
public interface CommentService {

    /**
     * 保存评论（主评论/回复评论）
     * @param comment 评论实体
     */
    void saveComment(Comment comment);

    /**
     * 分页查询评论列表（包含热评 + 最新分页评论）
     * @param type 资源类型（SONG/ALBUM等）
     * @param targetId 资源ID
     * @param page 页码（前端传入，从1开始）
     * @param size 每页条数
     * @return 评论列表数据（hotComments + latestComments + total + totalPages）
     */
    Map<String, Object> getCommentList(String type, String targetId, int page, int size, Long currentUserId);

    /**
     * 评论点赞（点赞数+1）
     * @param commentId 评论ID
     */
//    void likeComment(String commentId);

    /**
     * 删除评论（含权限校验 + 父评论回复数扣减）
     * @param id  要删除的评论ID
     * @param uid 当前登录用户ID（用于权限校验）
     * @return 操作结果提示（成功/失败信息）
     */
    String deleteComment(String id, Long uid);

    // 点赞去重（切换点赞状态）
    boolean toggleLike(String commentId, Long userId);

    IPage<Comment> getReceivedReplies(Long userId, int page, int size);
}