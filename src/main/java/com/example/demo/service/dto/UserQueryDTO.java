package com.example.demo.service.dto;

import lombok.Data;

@Data
public class UserQueryDTO {
    private String nickname; // 按昵称模糊搜
    private String contact;  // 按邮箱或手机号搜
    private Integer status;  // 按状态筛选 (1正常 0禁用)
    private Integer page = 1;
    private Integer size = 10;
}