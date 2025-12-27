package com.example.demo.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.demo.entity.SysLog;
import com.example.demo.service.SysLogService;
import com.example.demo.service.dto.LogQueryDTO;
import com.example.demo.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/logs")
public class AdminLogController {

    @Autowired
    private SysLogService sysLogService;

    @GetMapping
    public Result<Page<SysLog>> listLogs(LogQueryDTO query) {
        return Result.success(sysLogService.queryLogs(query));
    }
}
