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
            @RequestParam String remark
    ) {
        // 这里在实际业务中，如果 status=1，可能需要自动调用 songService.removeById(targetId)
        // 为了解耦，陈建国可以先标记为“已处理”，然后手动去歌曲管理页下架
        reportService.handleReport(id, status, remark);
        return Result.success("处理完成");
    }
}