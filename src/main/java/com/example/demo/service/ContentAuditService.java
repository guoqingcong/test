package com.example.demo.service;


import com.example.demo.service.dto.AuditResultDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.util.HashMap;
import java.util.Map;

/**
 * 内容审核服务 接口
 */
public interface ContentAuditService {

    /**
     * 检查内容是否包含敏感/违禁信息
     * @param content 待审核内容（评论/文章/私信等）
     * @return true=包含违禁内容，false=内容正常
     */
    boolean isSensitiveContent(String content);
}