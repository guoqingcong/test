package com.example.demo.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.demo.entity.Report;

public interface ReportService extends IService<Report> {
    // 分页查询举报（支持按状态筛选）
    Page<Report> listReportsByPage(Integer pageNum, Integer pageSize, Integer status);

    // 处理举报（更新状态、备注、处理时间）
    boolean handleReport(Long id, Integer status, String remark);
}