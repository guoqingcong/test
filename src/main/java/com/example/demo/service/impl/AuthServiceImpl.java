package com.example.demo.service.impl;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.ReUtil;
import cn.hutool.crypto.digest.BCrypt;
import cn.hutool.http.HttpUtil; // 类比 Python 的 requests
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil; // 类比 Python 的 json
import cn.hutool.jwt.JWTUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.demo.common.enums.AuthScene;
import com.example.demo.config.JwtConfig;
import com.example.demo.dao.UserMapper;
import com.example.demo.entity.User;
import com.example.demo.service.AuthService;
import com.example.demo.service.dto.LoginDTO;
import com.example.demo.service.dto.RegisterDTO;
import com.example.demo.service.dto.ResetPasswordDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private JwtConfig jwtConfig;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private StringRedisTemplate redisTemplate;

    // 🔥 注入邮件发送器
    @Autowired
    private JavaMailSender mailSender;

    // 🔥 从配置文件读取短信参数
    @Value("${sms.url}")
    private String smsUrl;

    @Value("${sms.account}")
    private String smsAccount;

    @Value("${sms.password}")
    private String smsPassword;

    // 🔥 从配置文件读取发件人邮箱
    @Value("${spring.mail.username}")
    private String fromEmail;

    // Redis Key 前缀，只保留基础部分
    private static final String BASE_PREFIX = "auth:code:";

    /**
     * 生成完整的 Redis Key
     * 格式: auth:code:{场景}:{账号}
     */
    private String getRedisKey(String target, AuthScene scene) {
        return BASE_PREFIX + scene.getCode() + ":" + target;
    }

    /**
     * 1. 发送验证码 (增加了 type 参数)
     */
    @Override
    public void sendCode(String target, String type) {
        // 校验 type 是否合法
        AuthScene scene = AuthScene.getByCode(type);
        if (scene == null) {
            throw new RuntimeException("非法的业务场景类型");
        }

        // 邮箱手机号格式校验
        boolean isEmail = ReUtil.isMatch("\\w+@\\w+\\.\\w+", target);
        boolean isPhone = ReUtil.isMatch("1[3-9]\\d{9}", target);
        if (!isEmail && !isPhone) throw new RuntimeException("格式错误");

        // 生成带场景的 Key
        String key = getRedisKey(target, scene);

        // 防刷校验 (针对特定场景防刷)
        if (Boolean.TRUE.equals(redisTemplate.hasKey(key))) {
            throw new RuntimeException("验证码发送太频繁，请稍后再试");
        }

        String code = RandomUtil.randomNumbers(6);

        // 发送逻辑 (保持不变)
        if (isEmail) sendRealEmail(target, code);
        else sendRealSms(target, code);

        // 存入 Redis (带场景Key)
        redisTemplate.opsForValue().set(key, code, 5, TimeUnit.MINUTES);
    }

    /**
     * 🔥 真实发送短信 (对应 Python send_sms_code)
     */
    private void sendRealSms(String mobile, String code) {
        String content = "您的验证码是：" + code + "。请不要把验证码泄露给其他人。";

        // 构建请求参数
        Map<String, Object> paramMap = new HashMap<>();
        paramMap.put("account", smsAccount);
        paramMap.put("password", smsPassword);
        paramMap.put("mobile", mobile);
        paramMap.put("content", content);
        paramMap.put("format", "json");

        try {
            // 使用 Hutool 发送 POST 请求 (类似 requests.post)
            String result = HttpUtil.post(smsUrl, paramMap);

            // 解析 JSON 结果
            JSONObject json = JSONUtil.parseObj(result);
            Integer resultCode = json.getInt("code");

            // 互亿无线返回 code == 2 代表成功
            if (resultCode == null || resultCode != 2) {
                System.err.println("短信发送失败: " + result);
                throw new RuntimeException("短信发送失败，服务商返回：" + json.getStr("msg"));
            }
            System.out.println(">>> 短信发送成功: " + mobile);

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("短信服务连接异常");
        }
    }

    /**
     * 🔥 真实发送邮件 (对应 Python send_email_code)
     */
    private void sendRealEmail(String to, String code) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail); // 发件人
            message.setTo(to);          // 收件人
            message.setSubject("【Melody Music】登录验证码");
            message.setText("【Melody Music】您正在注册/登录账号，\n\n验证码：" + code + "\n\n提供给他人会导致账号泄露，若非本人操作，请忽略此邮件。");

            mailSender.send(message);
            System.out.println(">>> 邮件发送成功: " + to);
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("邮件发送失败，请检查邮箱地址");
        }
    }

    // --- 注册和登录 ---

    @Override
    public void register(RegisterDTO dto) {
        String target;
        String column;
        if (StringUtils.hasText(dto.getEmail())) {
            target = dto.getEmail();
            column = "email";
        } else if (StringUtils.hasText(dto.getPhone())) {
            target = dto.getPhone();
            column = "phone";
        } else {
            throw new RuntimeException("必须填写邮箱或手机号");
        }

        // 去“注册”的桶里找验证码
        String key = getRedisKey(target, AuthScene.REGISTER);
        String cacheCode = redisTemplate.opsForValue().get(key);
        if (cacheCode == null || !cacheCode.equals(dto.getCode())) {
            throw new RuntimeException("验证码错误或已失效");
        }

        QueryWrapper<User> query = new QueryWrapper<>();
        query.eq(column, target);
        if (userMapper.selectCount(query) > 0) {
            throw new RuntimeException("该账号已被注册");
        }

        if (!checkPasswordComplexity(dto.getPassword())) {
            throw new RuntimeException("密码格式不符合要求");
        }

        User user = new User();
        if ("email".equals(column)) user.setEmail(target);
        if ("phone".equals(column)) user.setPhone(target);
        user.setPassword(BCrypt.hashpw(dto.getPassword()));
        user.setStatus(1);
        user.setAvatar("default.png");
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());


        userMapper.insert(user);
        redisTemplate.delete(key);
    }

    @Override
    public String login(LoginDTO dto) {
        // 1. 构建查询条件
        QueryWrapper<User> query = new QueryWrapper<>();

        // 根据 type 精确查询
        if ("email".equals(dto.getType())) {
            query.eq("email", dto.getAccount());
        } else if ("phone".equals(dto.getType())) {
            query.eq("phone", dto.getAccount());
        } else {
            // 防御性编程：防止前端传了奇怪的类型
            throw new RuntimeException("不支持的登录方式");
        }

        // 必须过滤掉已逻辑删除的用户
        query.eq("is_deleted", 0);
        User user = userMapper.selectOne(query);

        // 2. 账号不存在检查
        if (user == null) {
            throw new RuntimeException("账号或密码错误");
        }

        // 3. 密码比对
        if (!BCrypt.checkpw(dto.getPassword(), user.getPassword())) {
            throw new RuntimeException("账号或密码错误");
        }

        // 4. 状态检查
        if (user.getStatus() == 0) {
            throw new RuntimeException("该账号已被禁用，请联系管理员");
        }

        // 5. 生成 Token
        Map<String, Object> payload = new HashMap<>();
        payload.put("uid", user.getId());
        payload.put("nickname", user.getNickname());
        payload.put("role", "user");


        // 从配置中获取密钥并转换为 byte[]
        byte[] keyBytes = jwtConfig.getSecret().getBytes();
        return JWTUtil.createToken(payload, keyBytes);
    }

    @Override
    public void resetPassword(ResetPasswordDTO dto) {
        String target = dto.getTarget();
        // 1. 校验验证码
        // 去“重置密码”的桶里找验证码
        String key = getRedisKey(target, AuthScene.RESET_PASSWORD);
        String cacheCode = redisTemplate.opsForValue().get(key);
        if (cacheCode == null || !cacheCode.equals(dto.getCode())) {
            throw new RuntimeException("验证码错误或已失效");
        }

        // 2. 查询用户
        QueryWrapper<User> query = new QueryWrapper<>();
        query.eq("email", target).or().eq("phone", target);
        User user = userMapper.selectOne(query);

        if (user == null) {
            throw new RuntimeException("该账号不存在");
        }

        // 3. 校验密码复杂度 (复用之前的逻辑)
        if (!checkPasswordComplexity(dto.getPassword())) {
            throw new RuntimeException("新密码格式不符合要求");
        }

        // 4. 更新密码
        user.setPassword(BCrypt.hashpw(dto.getPassword()));
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);

        // 5. 清除验证码
        redisTemplate.delete(key);
    }

    private boolean checkPasswordComplexity(String pwd) {
        if (pwd == null || pwd.length() < 8 || pwd.length() > 16) return false;
        int types = 0;
        if (pwd.matches(".*[a-zA-Z].*")) types++;
        if (pwd.matches(".*[0-9].*")) types++;
        if (pwd.matches(".*[^a-zA-Z0-9].*")) types++;
        return types >= 2;
    }
}