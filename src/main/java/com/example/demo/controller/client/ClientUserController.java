package com.example.demo.controller.client;

import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.demo.dao.UserMapper;
import com.example.demo.entity.User;
import com.example.demo.service.AuthService;
import com.example.demo.service.UserService;
import com.example.demo.service.dto.*;
import com.example.demo.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/client/user")
public class ClientUserController {

    @Autowired
    private UserService userService;
    @Autowired
    private UserMapper userMapper;

    @Autowired
    private AuthService authService;

    /**
     * 获取用户主页数据
     */
    @GetMapping("/home/{id}")
    public Result<UserHomeVO> getHome(@PathVariable Long id) {
        return Result.success(userService.getUserHomeData(id));
    }

    // 供前端切换“最近一周”和“所有时间”调用
    @GetMapping("/rank")
    public Result<List<SongRankVO>> getRank(@RequestParam Long userId, @RequestParam String type) {
        return Result.success(userService.getUserListenRank(userId, type));
    }

    /**
     * 1. 更新基本资料 (昵称、性别、介绍、头像)
     */
    @PutMapping("/update")
    public Result<String> updateProfile(@RequestBody User user, @RequestAttribute("uid") Long uid) {
        return userService.updateProfile(user, uid);
    }

    /**
     * 获取用户等级中心数据
     * @param userId 路径上的用户ID
     * @param currentUid 拦截器解析出的当前登录用户ID (用于鉴权)
     */
    @GetMapping("/level-info/{userId}")
    public Result<UserLevelVO> getLevelInfo(
            @PathVariable Long userId,
            @RequestAttribute(value = "uid", required = false) Long currentUid
    ) {
        UserLevelVO levelInfo = userService.getUserLevelInfo(userId);

        if (levelInfo == null) {
            return Result.error("获取等级信息失败");
        }

        return Result.success(levelInfo);
    }


    /**
     * 2. 修改密码 (需验证原密码)
     */
    @PostMapping("/update-password")
    public Result<String> updatePassword(@RequestBody UpdatePasswordDTO dto, @RequestAttribute("uid") Long uid) {
        return userService.updatePassword(dto, uid);
    }

    /**
     * 3. 绑定/更换手机或邮箱 (需验证码)
     */
    @PostMapping("/bind-info")
    public Result<String> bindInfo(@RequestBody BindDTO dto, @RequestAttribute("uid") Long uid) {
        return userService.bindInfo(dto, uid);
    }


    /**
     * 发送绑定用途的验证码
     * @param target 手机号或邮箱
     */
    @GetMapping("/send-code")
    public Result<String> sendBindCode(@RequestParam String target) {
        // 调用你 AuthServiceImpl 里的逻辑
        // 这里固定传 "bind" 场景
        authService.sendCode(target, "bind");
        return Result.success("验证码发送成功");
    }
}
