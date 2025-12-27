package com.example.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.demo.entity.Report;
import com.example.demo.dao.ReportMapper;
import com.example.demo.service.ReportService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class ReportServiceImpl extends ServiceImpl<ReportMapper, Report> implements ReportService {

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
    public boolean handleReport(Long id, Integer status, String remark) {
        // 1. 校验举报记录是否存在
        Report report = this.getById(id);
        if (report == null) {
            throw new IllegalArgumentException("举报记录不存在");
        }

        // 2. 更新举报状态、备注和处理时间
        report.setStatus(status);
        report.setHandleRemark(remark);
        report.setHandleTime(LocalDateTime.now());

        // 3. 若需扩展业务逻辑（如自动处理被举报对象），可在此添加
        // if (status == 1) { ... }

        return this.updateById(report);
    }
}