package com.example.demo.service.dto;

import lombok.Data;

import java.util.List;

// 批量审核
@Data
public class BatchAuditDTO {
    private List<Long> ids; // 批量选中的ID
    private Integer status; // 1:通过 3:驳回
    private String remark;  // 驳回原因
}
