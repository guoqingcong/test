package com.example.demo.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.demo.entity.Report;
import com.example.demo.entity.User;

public interface ReportService extends IService<Report> {
    // 分页查询举报（支持按状态筛选）
    Page<Report> listReportsByPage(Integer pageNum, Integer pageSize, Integer status);

    // 处理举报（更新状态、备注、处理时间）
    boolean handleReport(Long id, Integer status, String remark);

    /**
     * 提交评论举报
     * @param commentId 评论ID
     * @param reason 举报理由
     * @param userInfo 举报用户信息
     */
    void submitCommentReport(String commentId, String reason, User userInfo);


    IPage<Report> getMyReports(Long userId, int page, int size);
}