package com.example.demo.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.demo.entity.Admin;
import com.example.demo.service.dto.AdminCreateDTO;
import com.example.demo.service.dto.AdminLoginDTO;

import java.util.Map;

public interface AdminService extends IService<Admin> {

    /**
     * 管理员登录
     * @return JWT Token
     */
    String login(AdminLoginDTO dto);

    /**
     * 创建管理员 (测试用)
     */
    void createAdmin(AdminCreateDTO dto);
    /**
     * 统计信息
     */
    Map<String, Object> getDashboardStats();
}