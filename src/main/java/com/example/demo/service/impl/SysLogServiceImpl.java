package com.example.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.demo.dao.SysLogMapper;
import com.example.demo.entity.Admin;
import com.example.demo.entity.SysLog;
import com.example.demo.service.AdminService;
import com.example.demo.service.SysLogService;
import com.example.demo.service.dto.LogQueryDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Service
public class SysLogServiceImpl extends ServiceImpl<SysLogMapper, SysLog> implements SysLogService {

    @Autowired
    private AdminService adminService; // 用来查管理员名字

    @Override
    public Page<SysLog> queryLogs(LogQueryDTO query) {
        Page<SysLog> page = new Page<>(
                query.getPage() == null ? 1 : query.getPage(),
                query.getSize() == null ? 10 : query.getSize()
        );
        QueryWrapper<SysLog> wrapper = new QueryWrapper<>();

        if (StringUtils.hasText(query.getAdminName())) {
            wrapper.like("admin_name", query.getAdminName());
        }
        if (StringUtils.hasText(query.getModule())) {
            wrapper.eq("module", query.getModule());
        }
        wrapper.orderByDesc("create_time");

        return this.page(page, wrapper);
    }

    @Override
    public void saveLog(Long adminId, String module, String operation, String ip) {
        SysLog log = new SysLog();
        log.setAdminId(adminId);
        log.setModule(module);
        log.setOperation(operation);
        log.setIp(ip);
        log.setCreateTime(LocalDateTime.now());

        // 查询管理员昵称
        Admin admin = adminService.getById(adminId);
        if (admin != null) {
            log.setAdminName(admin.getNickname());
        } else {
            log.setAdminName("未知管理员");
        }

        this.save(log);
    }
}
