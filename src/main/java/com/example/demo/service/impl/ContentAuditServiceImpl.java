package com.example.demo.service.impl;

import com.example.demo.service.dto.AuditDataDTO;
import com.example.demo.service.dto.AuditResultDTO;
import com.example.demo.service.ContentAuditService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

/**
 * 内容审核服务 实现类（新的Impl类，专门处理审核逻辑）
 * 与CommentServiceImpl平级，互不耦合
 */
@Slf4j
@Service // 注册为Spring Bean，供其他类注入使用
public class ContentAuditServiceImpl implements ContentAuditService {

    // Flask审核接口地址（根据实际部署地址修改）
    private static final String FLASK_AUDIT_API_URL = "http://127.0.0.1:5000/api/audit/comment";

    // 注入HTTP请求工具
    @Autowired
    private RestTemplate restTemplate;

    /**
     * 具体审核逻辑：调用Flask接口，完成违禁词检测
     */
    @Override
    public boolean isSensitiveContent(String content) {
        // 1. 空值校验，避免无效调用
        if (content == null || content.trim().isEmpty()) {
            log.debug("待审核内容为空，直接判定为正常");
            return false;
        }

        try {
            // 2. 构造JSON请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            // 3. 构造请求参数（与Flask接口约定一致）
            Map<String, String> requestMap = new HashMap<>(1);
            requestMap.put("content", content.trim());

            // 4. 封装请求体（头 + 参数）
            HttpEntity<Map<String, String>> httpEntity = new HttpEntity<>(requestMap, headers);

            // 5. 调用Flask审核接口，自动解析返回结果
            AuditResultDTO auditResult = restTemplate.postForObject(
                    FLASK_AUDIT_API_URL,
                    httpEntity,
                    AuditResultDTO.class
            );

            // 6. 解析结果，层层校验
            if (auditResult == null) {
                log.error("Flask审核接口调用失败：返回结果为null");
                return false; // 兜底：判定正常
            }
            if (auditResult.getCode() != 200) {
                log.error("Flask审核接口业务异常");
                return false; // 兜底：判定正常
            }
            AuditDataDTO auditData = auditResult.getData();
            if (auditData == null) {
                log.error("Flask审核接口返回数据为空");
                return false; // 兜底：判定正常
            }

            // 7. 返回最终审核结果

            if ("block".equals(auditData.getAction())) {
                log.warn("内容包含违禁信息，审核不通过");
                return true;
            } else {
                log.debug("内容正常，审核通过");
                return false;
            }


        } catch (Exception e) {
            // 全局异常兜底：避免接口故障影响核心业务（评论发表）
            log.error("调用Flask审核接口发生异常，兜底判定为正常内容", e);
            return false;
        }
    }
}