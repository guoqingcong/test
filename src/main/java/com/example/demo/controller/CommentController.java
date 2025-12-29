package com.example.demo.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.demo.entity.Comment;
import com.example.demo.entity.User;
import com.example.demo.service.CommentService;
import com.example.demo.service.UserService;
import com.example.demo.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/comment")
public class CommentController {

    @Autowired
    private CommentService commentService;
    @Autowired
    private UserService userService;

    /**
     * 发表评论
     */
//    @PostMapping("/add")
//    public Result<String> add(
//            @RequestBody Comment comment,
//            @RequestAttribute("uid") Long uid
//    ) {
//        // 1. 从MySQL查询当前登录用户信息，补全评论发布人信息
//        User user = userService.getById(uid);
//        if (user == null) {
//            return Result.error("用户不存在");
//        }
//        comment.setUserId(uid);
//        comment.setNickname(user.getNickname());
//        comment.setAvatar(user.getAvatar());
//
//        // 2. 无需额外处理parentId：前端已传递指向顶层主评论的parentId
//        // 自动接收前端传递的 replyToUserId 和 replyToNickname（无需手动查询，前端已携带）
//        // 若需校验被回复人合法性，可在此处添加（可选）
//
//        if (comment.getReplyToUserId() != null) {
//            User replyToUser = userService.getById(comment.getReplyToUserId());
//            if (replyToUser == null) {
//                return Result.error("被回复用户不存在");
//            }
//            // 强制同步被回复人昵称，确保准确性（可选，替代前端传递）
//            comment.setReplyToNickname(replyToUser.getNickname());
//        }
//
//
//        // 3. 保存评论
//        commentService.saveComment(comment);
//        return Result.success("发表成功");
//    }

    @PostMapping("/add")
    public Result<String> add(@RequestBody Comment comment, @RequestAttribute("uid") Long uid) {
        // 1. 必传字段：设置用户ID（从拦截器获取，确保安全，不可篡改）
        comment.setUserId(uid);

        // 2. 兜底处理：如果前端未传递昵称/头像，可选择查库（可选，推荐保留兜底）
        if (comment.getNickname() == null || comment.getNickname().trim().isEmpty()) {
            // 可选：如需兜底，此处保留原有查库逻辑；无需兜底可删除该if块
             User user = userService.getById(uid);
             if (user != null) {
                 comment.setNickname(user.getNickname());
                 comment.setAvatar(user.getAvatar());
             } else {
                 return Result.error("用户不存在");
             }
//            comment.setNickname("匿名用户"); // 默认兜底昵称
//            comment.setAvatar("/default-avatar.png"); // 默认兜底头像
        }
        if (comment.getAvatar() == null || comment.getAvatar().trim().isEmpty()) {
            comment.setAvatar("/default-avatar.png"); // 默认兜底头像
        }

        // 3. 调用服务层保存评论（时间由服务层设置，也可在此处设置）
        commentService.saveComment(comment);

        return Result.success("发表成功");
    }

    /**
     * 获取评论列表
     */
    @GetMapping("/list")
    public Result<Map<String, Object>> list(
            @RequestParam String type,
            @RequestParam String targetId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestAttribute(value = "uid", required = false) Long currentUserId
    ) {
        Map<String, Object> commentMap = commentService.getCommentList(type, targetId, page, size, currentUserId);
        return Result.success(commentMap);
    }

    @PutMapping("/{commentId}/toggleLike")
    public Result<Boolean> toggleLike(@PathVariable String commentId, @RequestAttribute("uid") Long uid) {
        boolean isLiked = commentService.toggleLike(commentId, uid);
        return Result.success(isLiked);
    }

//    /**
//     * 点赞评论
//     */
//    @PostMapping("/like/{id}")
//    public Result<String> like(@PathVariable String id) {
//        commentService.likeComment(id);
//        return Result.success("点赞成功");
//    }


    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable String id, @RequestAttribute("uid") Long uid) {
        String resultMsg = commentService.deleteComment(id, uid);
        if ("删除成功".equals(resultMsg)) {
            return Result.success(resultMsg);
        } else {
            return Result.error(resultMsg);
        }
    }


    @GetMapping("/replies/my")
    public Result<IPage<Comment>> getMyReceivedReplies(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestAttribute("uid") Long uid
    ) {
        return Result.success(commentService.getReceivedReplies(uid, page, size));
    }
}
