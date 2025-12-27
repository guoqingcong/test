package com.example.demo.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.demo.entity.SysLog;
import com.example.demo.service.dto.LogQueryDTO;

public interface SysLogService extends IService<SysLog> {
    // 分页查询日志
    Page<SysLog> queryLogs(LogQueryDTO query);
    // 记录日志 (供 AOP 调用)
    void saveLog(Long adminId, String module, String operation, String ip);
}
