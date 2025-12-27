package com.example.demo.service.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

@Data
public class UserExcelVO {
    @ExcelProperty("用户ID")
    private Long id;

    @ExcelProperty("昵称")
    private String nickname;

    @ExcelProperty("邮箱")
    private String email;

    @ExcelProperty("手机号")
    private String phone;

    @ExcelProperty("性别") // 需要转换 0->女 1->男
    private String gender;

    @ExcelProperty("账号状态") // 需要转换 1->正常 0->禁用
    private String status;

    @ExcelProperty("注册时间")
    private String createTime;
}