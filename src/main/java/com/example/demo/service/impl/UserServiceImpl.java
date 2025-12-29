package com.example.demo.service.impl;

import cn.hutool.core.util.ReUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.demo.common.enums.AuthScene;
import com.example.demo.dao.*;
import com.example.demo.entity.Playlist;
import com.example.demo.entity.Song;
import com.example.demo.entity.User;
import com.example.demo.service.UserService;
import com.example.demo.service.dto.*;
import com.example.demo.utils.LevelUtils;
import com.example.demo.utils.Result;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.net.URLEncoder;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Autowired
    private SongMapper songMapper;
    @Autowired
    private PlaylistMapper playlistMapper;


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






























































    @Autowired
    private UserSongStatsMapper userSongStatsMapper;
    @Autowired
    private ListenLogMapper listenLogMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private StringRedisTemplate redisTemplate;

    @Override
    public UserHomeVO getUserHomeData(Long userId) {
        UserHomeVO vo = new UserHomeVO();

        // 任务 1: 用户基本信息
        CompletableFuture<User> userFuture = CompletableFuture.supplyAsync(() -> {
            User user = this.getById(userId);
            if (user != null) user.setPassword(null);
            return user;
        });

        // 任务 2: 听歌排行 (已经过上面批量优化)
        CompletableFuture<List<SongRankVO>> rankFuture = CompletableFuture.supplyAsync(() ->
                getUserListenRank(userId, "all")
        );

        // 任务 3: 创建的歌单
        CompletableFuture<List<Playlist>> createdFuture = CompletableFuture.supplyAsync(() ->
                playlistMapper.selectList(new QueryWrapper<Playlist>().eq("user_id", userId))
        );

        // 任务 4: 收藏的歌单
        CompletableFuture<List<Playlist>> collectedFuture = CompletableFuture.supplyAsync(() ->
                playlistMapper.getCollectedPlaylists(userId)
        );

        // 等待所有异步任务完成
        CompletableFuture.allOf(userFuture, rankFuture, createdFuture, collectedFuture).join();

        try {
            vo.setUser(userFuture.get());
            vo.setListenRank(rankFuture.get());
            vo.setCreatedPlaylists(createdFuture.get());
            vo.setCollectedPlaylists(collectedFuture.get());
        } catch (Exception e) {
            log.error("获取个人主页数据异常", e);
        }

        return vo;
    }

    @Override
    public List<SongRankVO> getUserListenRank(Long userId, String type) {
        List<UserSongStatsDTO> stats = "week".equals(type)
                ? listenLogMapper.getWeeklyRank(userId, 10)
                : userSongStatsMapper.getAllTimeRank(userId, 10);

        if (stats.isEmpty()) return new ArrayList<>();

        // 1. 提取所有歌曲 ID
        List<Long> songIds = stats.stream().map(UserSongStatsDTO::getSongId).collect(Collectors.toList());

        // 2. 一次性查出所有歌曲 (MyBatis-Plus 批量查询)
        List<Song> songList = songMapper.selectBatchIds(songIds);
        // 转为 Map 方便匹配
        Map<Long, Song> songMap = songList.stream().collect(Collectors.toMap(Song::getId, s -> s));

        // 3. 组装结果 (无需再查数据库)
        return stats.stream().map(s -> {
            SongRankVO r = new SongRankVO();
            r.setSong(songMap.get(s.getSongId()));
            r.setPlayCount(s.getPlayCount());
            return r;
        }).collect(Collectors.toList());
    }

    @Override
    public UserLevelVO getUserLevelInfo(Long userId) {
        User user = userMapper.selectById(userId);
        int count = user.getListenCount() != null ? user.getListenCount() : 0;

        int currentLevel = LevelUtils.calculateLevel(count);
        Integer nextThreshold = LevelUtils.getNextLevelThreshold(currentLevel);

        UserLevelVO vo = new UserLevelVO();
        vo.setCurrentLevel(currentLevel);
        vo.setLevelName(LevelUtils.getLevelName(currentLevel));
        vo.setCurrentListenCount(count);

        if (nextThreshold != null) {
            vo.setNextLevel(currentLevel + 1);
            vo.setNextLevelThreshold(nextThreshold);
            vo.setSongsNeeded(nextThreshold - count);
            // 计算百分比: (当前数 / 下一级总数) * 100
            vo.setProgressPercentage(Math.min(100.0, (count * 100.0) / nextThreshold));
        } else {
            vo.setNextLevel(currentLevel);
            vo.setProgressPercentage(100.0);
        }
        return vo;
    }
    /**
     * 1. 更新基本资料
     */
    @Override
    public Result<String> updateProfile(User user, Long uid) {
        // 安全性检查：强制设置ID为当前登录用户
        user.setId(uid);

        // 昵称唯一性校验
        if (StringUtils.hasText(user.getNickname())) {
            Long count = userMapper.selectCount(new QueryWrapper<User>()
                    .eq("nickname", user.getNickname())
                    .ne("id", uid)); // 排除自己
            if (count > 0) {
                return Result.error("该昵称已被占用");
            }
        }

        // 保护敏感字段不被此接口修改
        user.setPassword(null);

        user.setListenCount(null);
        user.setUpdateTime(LocalDateTime.now());

        if (userMapper.updateById(user) > 0) {
            return Result.success("资料更新成功");
        }
        return Result.error("更新失败");
    }

    /**
     * 2. 修改密码
     */
    @Override
    public Result<String> updatePassword(UpdatePasswordDTO dto, Long uid) {
        User user = userMapper.selectById(uid);

        // 校验原密码：使用 BCrypt.checkpw
        if (!BCrypt.checkpw(dto.getOldPassword(), user.getPassword())) {
            return Result.error("原密码错误");
        }

        // 校验新密码复杂度
        if (!checkPasswordComplexity(dto.getNewPassword())) {
            return Result.error("新密码格式不符合要求（8-16位，需包含字母、数字或符号中的两种）");
        }

        // 加密新密码并保存
        user.setPassword(BCrypt.hashpw(dto.getNewPassword()));
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);

        return Result.success("密码修改成功");
    }

    /**
     * 3. 绑定手机/邮箱
     */
    @Override
    public Result<String> bindInfo(BindDTO dto, Long uid) {
        String target = dto.getTarget();
        String type = dto.getType(); // "phone" 或 "email"

        // 格式校验
        if ("email".equals(type) && !ReUtil.isMatch("\\w+@\\w+\\.\\w+", target)) {
            return Result.error("邮箱格式不正确");
        }
        if ("phone".equals(type) && !ReUtil.isMatch("1[3-9]\\d{9}", target)) {
            return Result.error("手机号格式不正确");
        }

        // 验证码校验：去 Redis 匹配 BIND 场景的验证码
        String key = "auth:code:" + AuthScene.BIND.getCode() + ":" + target;
        String cacheCode = redisTemplate.opsForValue().get(key);
        System.out.println("key"+key);
        if (cacheCode == null || !cacheCode.equals(dto.getCode())) {
            return Result.error("验证码错误或已失效");
        }

        // 唯一性检查：目标地址是否已被他人绑定
        Long count = userMapper.selectCount(new QueryWrapper<User>()
                .eq(type, target)
                .ne("id", uid));
        if (count > 0) {
            return Result.error("该" + ("phone".equals(type) ? "手机号" : "邮箱") + "已被其他账号绑定");
        }

        // 执行绑定更新
        User updateData = new User();
        updateData.setId(uid);
        if ("phone".equals(type)) updateData.setPhone(target);
        else updateData.setEmail(target);
        updateData.setUpdateTime(LocalDateTime.now());

        userMapper.updateById(updateData);
        redisTemplate.delete(key); // 销毁验证码

        return Result.success("绑定成功");
    }

    /**
     * 密码复杂度校验逻辑 (复用自 AuthServiceImpl)
     */
    private boolean checkPasswordComplexity(String pwd) {
        if (pwd == null || pwd.length() < 8 || pwd.length() > 16) return false;
        int types = 0;
        if (pwd.matches(".*[a-zA-Z].*")) types++;
        if (pwd.matches(".*[0-9].*")) types++;
        if (pwd.matches(".*[^a-zA-Z0-9].*")) types++;
        return types >= 2;
    }
}