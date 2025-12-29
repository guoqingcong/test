package com.example.demo.repository;

import com.example.demo.entity.Comment;
//import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface CommentRepository extends MongoRepository<Comment, String> {

    // 按照类型和目标ID分页查询主评论 (parentId 为空)
    Page<Comment> findByTypeAndTargetIdAndParentIdIsNull(String type, String targetId, Pageable pageable);

    // 查询热门评论 (点赞数前 5)
    List<Comment> findTop5ByTypeAndTargetIdAndParentIdIsNullOrderByLikeCountDesc(String type, String targetId);

    // 查询某条主评论下的所有子回复
    List<Comment> findByParentIdOrderByCreateTimeAsc(String parentId);

    // 核心新增：查找点赞数前5的主评论（按点赞数倒序，无父评论）
    List<Comment> findTop5ByTypeAndTargetIdAndParentIdIsNullOrderByLikeCountDesc(String type, Long targetId);
}
