package com.example.demo.utils;

/**
 * 通用数据校验工具类
 * 包含：邮箱、手机号、密码复杂度校验
 */
public class ValidateUtil {

    /**
     * 校验是否为合法邮箱格式
     * @param email 待校验邮箱
     * @return true-合法 false-非法
     */
    public static boolean isEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return false;
        }
        // 简易邮箱正则（可根据业务需求优化）
        String emailRegex = "\\w+@\\w+\\.\\w+";
        return email.matches(emailRegex);
    }

    /**
     * 校验是否为合法手机号格式（国内11位手机号）
     * @param phone 待校验手机号
     * @return true-合法 false-非法
     */
    public static boolean isPhone(String phone) {
        if (phone == null || phone.trim().isEmpty()) {
            return false;
        }
        // 国内手机号正则（13-9开头，后续9位数字）
        String phoneRegex = "1[3-9]\\d{9}";
        return phone.matches(phoneRegex);
    }

    /**
     * 校验账号是否为合法格式（邮箱或手机号）
     * @param target 待校验账号（邮箱/手机号）
     * @return true-合法 false-非法
     */
    public static boolean isValidAccount(String target) {
        return isEmail(target) || isPhone(target);
    }

    /**
     * 校验密码复杂度
     * 要求：8-16位，至少包含2种类型（字母、数字、特殊字符）
     * @param pwd 待校验密码
     * @return true-符合要求 false-不符合
     */
    public static boolean checkPasswordComplexity(String pwd) {
        if (pwd == null || pwd.length() < 8 || pwd.length() > 16) {
            return false;
        }
        int types = 0;
        // 包含字母
        if (pwd.matches(".*[a-zA-Z].*")) {
            types++;
        }
        // 包含数字
        if (pwd.matches(".*[0-9].*")) {
            types++;
        }
        // 包含特殊字符（非字母、非数字）
        if (pwd.matches(".*[^a-zA-Z0-9].*")) {
            types++;
        }
        // 至少2种类型
        return types >= 2;
    }
}
