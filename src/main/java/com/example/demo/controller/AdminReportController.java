package com.example.demo.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.demo.common.annotation.LogOperation;
import com.example.demo.entity.Report;
import com.example.demo.service.ReportService; // 需自行创建
import com.example.demo.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/admin/reports")
public class AdminReportController {

    @Autowired
    private ReportService reportService;

    // 分页获取举报
    @GetMapping
    public Result<Page<Report>> listReports(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer status
    ) {
        // 调用Service封装的分页查询方法
        Page<Report> reportPage = reportService.listReportsByPage(page, size, status);
        return Result.success(reportPage);
    }

    // 处理举报
    @LogOperation(module = "举报管理", operation = "处理举报")
    @PutMapping("/{id}")
    public Result<String> handleReport(
            @PathVariable Long id,
            @RequestParam Integer status,
            @RequestParam(required = false) String remark
    ) {
        // 参数合法性校验
        if (status != 1 && status != 2) {
            return Result.error("非法的处理状态");
        }

        boolean success = reportService.handleReport(id, status, remark);
        return success ? Result.success("处理完成，违规内容已下架") : Result.error("处理失败");
    }
}