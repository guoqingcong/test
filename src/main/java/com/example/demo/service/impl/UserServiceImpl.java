package com.example.demo.service.impl;

import cn.hutool.crypto.digest.BCrypt;
import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.demo.dao.UserMapper;
import com.example.demo.entity.User;
import com.example.demo.service.UserService;
import com.example.demo.service.dto.UserExcelVO;
import com.example.demo.service.dto.UserQueryDTO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.net.URLEncoder;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Override
    public Page<User> queryUsers(UserQueryDTO query) {
        // 1. 设置分页
        Page<User> page = new Page<>(
                query.getPage() == null ? 1 : query.getPage(),
                query.getSize() == null ? 10 : query.getSize()
        );

        // 2. 构建查询条件
        QueryWrapper<User> wrapper = new QueryWrapper<>();

        // 昵称模糊搜索
        if (StringUtils.hasText(query.getNickname())) {
            wrapper.like("nickname", query.getNickname());
        }
        // 账号(邮箱/手机)搜索
        if (StringUtils.hasText(query.getContact())) {
            wrapper.and(w -> w.like("email", query.getContact())
                    .or()
                    .like("phone", query.getContact()));
        }
        // 状态筛选
        if (query.getStatus() != null) {
            wrapper.eq("status", query.getStatus());
        }

        wrapper.orderByDesc("create_time");

        // 3. 执行查询
        this.page(page, wrapper);

        // 4. 🔥 核心逻辑：密码脱敏 (防止管理员接口泄露用户哈希值)
        if (page.getRecords() != null) {
            page.getRecords().forEach(u -> u.setPassword(null));
        }

        return page;
    }

    @Override
    public void changeStatus(Long id, Integer status) {
        User user = new User();
        user.setId(id);
        user.setStatus(status);
        this.updateById(user);
    }

    @Override
    public void resetPassword(Long userId, String newPassword) {
        User user = new User();
        user.setId(userId);
        // 🔥 核心：加密后再存储
        user.setPassword(BCrypt.hashpw(newPassword));
        this.updateById(user);
    }

    @Override
    public void exportUsers(HttpServletResponse response) throws IOException {
        // 1. 设置响应头
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("用户列表", "UTF-8").replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

        // 2. 查询数据
        List<User> list = this.list();

        // 3. 数据转换 (处理性别、状态、时间格式)
        List<UserExcelVO> exportList = list.stream().map(u -> {
            UserExcelVO vo = new UserExcelVO();
            vo.setId(u.getId());
            vo.setNickname(u.getNickname());
            vo.setEmail(u.getEmail());
            vo.setPhone(u.getPhone());

            // 转换性别
            String genderStr = "保密";
            if (u.getGender() != null) {
                if (u.getGender() == 1) genderStr = "男";
                else if (u.getGender() == 0) genderStr = "女";
            }
            vo.setGender(genderStr);

            // 转换状态
            vo.setStatus(u.getStatus() == 1 ? "正常" : "禁用");

            // 转换时间 (去掉 'T')
            if (u.getCreateTime() != null) {
                vo.setCreateTime(u.getCreateTime().toString().replace("T", " "));
            }
            return vo;
        }).collect(Collectors.toList());

        // 4. 写入 Excel
        EasyExcel.write(response.getOutputStream(), UserExcelVO.class)
                .sheet("用户数据")
                .doWrite(exportList);
    }
}