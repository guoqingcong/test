package com.example.demo.service.dto;

import lombok.Data;

import java.util.List;

@Data
public class AuditDataDTO {
    // 原有核心字段，无需改动
    private String action;
    // 新增：按需添加需要获取的字段，名称与 JSON 字段对应（驼峰命名自动映射下划线/小写）
    private List<String> ruleHits; // 对应 JSON 中的 rule_hits
    private Double score;          // 对应 JSON 中的 score
    private Boolean violation;     // 对应 JSON 中的 violation
    private String label;          // 对应 JSON 中的 label
    private String text;           // 对应 JSON 中的 text
}
