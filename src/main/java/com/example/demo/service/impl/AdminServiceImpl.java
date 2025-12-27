package com.example.demo.service.impl;

import cn.hutool.crypto.digest.BCrypt;
import cn.hutool.jwt.JWTUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.demo.config.JwtConfig;
import com.example.demo.dao.AdminMapper;
import com.example.demo.entity.Admin;
import com.example.demo.entity.Song;
import com.example.demo.service.AdminService;
import com.example.demo.service.SongService;
import com.example.demo.service.UserService;
import com.example.demo.service.dto.AdminCreateDTO;
import com.example.demo.service.dto.AdminLoginDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class AdminServiceImpl extends ServiceImpl<AdminMapper, Admin> implements AdminService {


    @Autowired
    private JwtConfig jwtConfig;

    @Autowired
    private UserService userService; // 注入其他Service
    @Autowired
    private SongService songService;

    // 注入 application.yml 中的 dev.secret 配置
    @Value("${dev.secret}")
    private String devSecret;

    @Override
    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalUser", userService.count());
        stats.put("totalSong", songService.count());
        stats.put("pendingAudit", songService.count(new QueryWrapper<Song>().eq("status", 0)));
        return stats;
    }

    @Override
    public String login(AdminLoginDTO dto) {
        // 1. 查询用户
        QueryWrapper<Admin> query = new QueryWrapper<>();
        query.eq("username", dto.getUsername());
        Admin admin = this.getOne(query);

        // 2. 校验是否存在
        if (admin == null) {
            throw new RuntimeException("管理员账号不存在");
        }

        // 3. 校验密码 (BCrypt)
        if (!BCrypt.checkpw(dto.getPassword(), admin.getPassword())) {
            throw new RuntimeException("密码错误");
        }

        // 4. 校验状态
        if (admin.getStatus() == 0) {
            throw new RuntimeException("该账号已被禁用");
        }

        // 5. 生成 Token
        Map<String, Object> payload = new HashMap<>();
        payload.put("uid", admin.getId());
        payload.put("username", admin.getUsername());
        payload.put("role", "admin"); // 关键标识

        // 建议放到配置文件中
        byte[] key = jwtConfig.getSecret().getBytes();
        return JWTUtil.createToken(payload, key);
    }

    @Override
    public void createAdmin(AdminCreateDTO dto) {
        // 1. 简单的开发密钥校验
        if (!devSecret.equals(dto.getDevSecret())) {
            throw new RuntimeException("开发密钥错误");
        }

        // 2. 查重
        QueryWrapper<Admin> query = new QueryWrapper<>();
        query.eq("username", dto.getUsername());
        if (this.count(query) > 0) {
            throw new RuntimeException("账号已存在");
        }

        // 3. 创建实体
        Admin admin = new Admin();
        admin.setUsername(dto.getUsername());
        admin.setNickname(dto.getNickname());
        admin.setPhone(dto.getPhone());
        admin.setStatus(1);
        admin.setCreateTime(LocalDateTime.now());

        // 4. 加密密码
        String encodedPwd = BCrypt.hashpw(dto.getPassword());
        admin.setPassword(encodedPwd);

        // 5. 保存
        this.save(admin);
    }
}