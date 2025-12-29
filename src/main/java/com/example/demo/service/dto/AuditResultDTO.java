package com.example.demo.service.dto;

import lombok.Data;

@Data
public class AuditResultDTO {
    private int code; // 接口状态码
    private String msg; // 提示信息
    private AuditDataDTO data; // 审核结果数据
}
