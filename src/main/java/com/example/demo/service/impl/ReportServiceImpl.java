package com.example.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.demo.entity.Comment;
import com.example.demo.entity.Report;
import com.example.demo.dao.ReportMapper;
import com.example.demo.entity.User;
import com.example.demo.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ReportServiceImpl extends ServiceImpl<ReportMapper, Report> implements ReportService {

    @Autowired
    RedisTemplate redisTemplate;

    @Override
    public Page<Report> listReportsByPage(Integer pageNum, Integer pageSize, Integer status) {
        Page<Report> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Report> query = new QueryWrapper<>();

        // 状态筛选逻辑封装在Service层
        if (status != null) {
            query.eq("status", status);
        }
        query.orderByDesc("create_time"); // 按创建时间倒序

        return this.page(page, query);
    }

    @Override
    @Transactional(rollbackFor = Exception.class) // 🔥 开启事务，保证 MySQL 和 MongoDB 操作的最终一致性
    public boolean handleReport(Long id, Integer status, String remark) {
        // 1. 校验举报记录
        Report report = this.getById(id);
        if (report == null) {
            throw new IllegalArgumentException("举报记录不存在");
        }

        // 2. 如果举报有效 (status=1)，执行自动下架逻辑
        if (status == 1) {
            processAutoAction(report);
        }

        // 3. 更新 MySQL 状态、备注和处理时间
        report.setStatus(status);
        report.setHandleRemark(remark);
        report.setHandleTime(LocalDateTime.now());

        return this.updateById(report);
    }

    /**
     * 自动处理被举报对象
     */
    private void processAutoAction(Report report) {
        // 类型 2 代表评论
        if (report.getType() == 2) {
            String commentId = report.getTargetId(); // 获取 MongoDB ID

            // 1. 查询原评论，检查是否为子评论
            Comment comment = mongoTemplate.findById(commentId, Comment.class);
            if (comment != null) {
                // 2. 如果是子评论，需要减少父评论的回复计数 (原子性减法)
                if (comment.getParentId() != null) {
                    mongoTemplate.updateFirst(
                            Query.query(Criteria.where("_id").is(comment.getParentId())),
                            new Update().inc("replyCount", -1),
                            Comment.class
                    );
                }

                // 3. 物理删除该违规评论
                mongoTemplate.remove(comment);

                // 4. 🔥 进阶：如果评论被删，记得清理对应的 Redis 点赞数据
                redisTemplate.delete("comment:likes:" + commentId);
            }
        }
        // 后续可扩展 type=0 (歌曲下架) 或 type=1 (封禁用户) 的逻辑
    }




























    @Autowired
    private MongoTemplate mongoTemplate;

    @Override // 实现接口定义的方法，编写具体业务逻辑
    public void submitCommentReport(String commentId, String reason, User userInfo) {
        // 1. 防重复校验：同一个用户不能重复举报同一条评论
        Long reporterId = userInfo.getId();
        QueryWrapper<Report> wrapper = new QueryWrapper<>();
        wrapper.eq("target_id", commentId)
                .eq("reporter_id", reporterId)
                .eq("type", 2); // 2 代表评论

        if (this.count(wrapper) > 0) {
            throw new RuntimeException("该评论您已举报过，请耐心等待后台处理");
        }

        // 2. 从 MongoDB 获取原评论作为证据快照
        Comment targetComment = mongoTemplate.findById(commentId, Comment.class);
        if (targetComment == null) {
            throw new RuntimeException("被举报的评论已不存在");
        }

        // 2. 构造并保存举报信息
        Report report = new Report();
        report.setTargetId(commentId);
        report.setReporterId(reporterId);
        report.setReporterName(userInfo.getNickname()); // 利用 redundancy 减少关联查询
        report.setDescription(targetComment.getContent());
        report.setType(2); // 评论类型
        report.setReason(reason);
        report.setStatus(0); // 待处理
        report.setCreateTime(LocalDateTime.now());

        this.save(report);
    }

    @Override
    public IPage<Report> getMyReports(Long userId, int page, int size) {
        Page<Report> pageParam = new Page<>(page, size);
        QueryWrapper<Report> wrapper = new QueryWrapper<>();
        // 只查询当前登录用户的记录，并按时间倒序排列
        wrapper.eq("reporter_id", userId).orderByDesc("create_time");
        return this.page(pageParam, wrapper);
    }
}