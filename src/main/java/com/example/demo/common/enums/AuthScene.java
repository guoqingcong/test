package com.example.demo.common.enums;

import lombok.Getter;

/**
 * 业务场景枚举
 * 用于区分验证码的用途，防止业务冲突（如注册的验证码被用于找回密码）
 */
@Getter
public enum AuthScene {
    // 定义三个枚举常量：场景码, 描述
    REGISTER("register", "注册账号"),
    LOGIN("login", "登录验证"),
    RESET_PASSWORD("reset", "重置密码"),
    BIND("bind", "账号绑定");

    private final String code; // 存入 Redis Key 的标识 (如 auth:code:register:...)
    private final String desc; // 描述信息 (仅用于记录或日志)

    AuthScene(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 根据字符串查找枚举 (用于 Controller 层参数解析)
     * @param code 前端传来的 type 字符串 (如 "register")
     * @return 对应的枚举对象，找不到返回 null
     */
    public static AuthScene getByCode(String code) {
        // 遍历所有枚举值进行匹配
        for (AuthScene scene : values()) {
            if (scene.code.equals(code)) {
                return scene;
            }
        }
        return null;
    }
}