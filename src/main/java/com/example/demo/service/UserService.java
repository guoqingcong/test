package com.example.demo.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.demo.entity.User;
import com.example.demo.service.dto.*;
import com.example.demo.utils.Result;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

public interface UserService extends IService<User> {

    /**
     * 管理员分页查询用户列表
     */
    Page<User> queryUsers(UserQueryDTO query);

    /**
     * 修改用户状态
     */
    void changeStatus(Long id, Integer status);
    /**
     * 重置指定用户的密码
     * @param userId 用户ID
     * @param newPassword 新密码 (明文)
     */
    void resetPassword(Long userId, String newPassword);
    /**
     * 导出用户列表
     */
    void exportUsers(HttpServletResponse response) throws IOException;

    UserHomeVO getUserHomeData(Long userId);

    List<SongRankVO> getUserListenRank(Long userId, String type);

    UserLevelVO getUserLevelInfo(Long userId);

    Result<String> updateProfile(User user, Long uid);

    Result<String> updatePassword(UpdatePasswordDTO dto, Long uid);

    Result<String> bindInfo(BindDTO dto, Long uid);
}