package com.example.demo.config;

import com.alibaba.fastjson2.JSON; // 建议引入 fastjson2 或 jackson 来序列化参数，如果没有，用 toString 也行
import com.example.demo.common.annotation.LogOperation;
import com.example.demo.entity.Song;
import com.example.demo.service.SysLogService;
import com.example.demo.service.dto.BatchAuditDTO;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.JoinPoint; // 🔥 注意引入 JoinPoint
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import com.example.demo.entity.Artist;
import org.springframework.util.StringUtils;

import java.util.List;

@Aspect
@Component
public class LogAspect {

    @Autowired
    private SysLogService sysLogService;

    /**
     * 处理完请求后执行
     */
    @AfterReturning(pointcut = "@annotation(log)", returning = "jsonResult")
    public void doAfterReturning(JoinPoint joinPoint, LogOperation log, Object jsonResult) {
        try {
            // 1. 获取 Request 和 用户ID
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes == null) return;
            HttpServletRequest request = attributes.getRequest();

            Object uidObj = request.getAttribute("uid");
            if (uidObj == null) return;
            Long uid = (Long) uidObj;
            String ip = request.getRemoteAddr();

            // 2. 🔥🔥🔥 核心：智能解析详细操作内容 🔥🔥🔥
            String detailOperation = parseDetail(log.operation(), joinPoint.getArgs());

            // 3. 保存日志
            sysLogService.saveLog(uid, log.module(), detailOperation, ip);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 解析参数，生成详细日志描述
     * @param baseOperation 注解上写的原始操作名 (如 "更新歌曲")
     * @param args 方法参数数组
     */
    private String parseDetail(String baseOperation, Object[] args) {
        if (args == null || args.length == 0) return baseOperation;

        StringBuilder sb = new StringBuilder(baseOperation);
        Object param = args[0]; // 通常 Controller 的主要参数在第一个

        // 场景 1：操作 Song 实体 (更新、单条下架)
        if (param instanceof Song) {
            Song song = (Song) param;
            sb.append(" [ID:").append(song.getId()).append("]");

            // 智能判断状态变化
            if (song.getStatus() != null) {
                if (song.getStatus() == 2) sb.append(" - 执行下架");
                else if (song.getStatus() == 1) sb.append(" - 执行上架/发布");
                else if (song.getStatus() == 0) sb.append(" - 重置为待审核");
            }
            // 如果改了标题
            if (song.getTitle() != null) {
                sb.append(" - 修改信息");
            }
        }

        // ：操作 Artist 实体 (新增/编辑)
        else if (param instanceof Artist) {
            Artist artist = (Artist) param;

            // 如果有ID，说明是编辑
            if (artist.getId() != null) {
                sb.append(" [ID:").append(artist.getId()).append("]");
            }

            // 记录歌手名字 (核心信息)
            if (StringUtils.hasText(artist.getName())) {
                sb.append(" [歌手:").append(artist.getName()).append("]");
            }

            // 记录地区信息 (可选)
            if (StringUtils.hasText(artist.getRegion())) {
                sb.append(" [地区:").append(artist.getRegion()).append("]");
            }
        }

        // 场景 2：批量审核 DTO
        else if (param instanceof BatchAuditDTO) {
            BatchAuditDTO dto = (BatchAuditDTO) param;
            String action = dto.getStatus() == 1 ? "通过" : "驳回";
            sb.append(" [数量:").append(dto.getIds().size()).append("]");
            sb.append(" - 结果:").append(action);
            sb.append(" - ID列表:").append(dto.getIds());
        }

        // 场景 3：批量删除 (List<Long>)
        else if (param instanceof List) {
            List<?> list = (List<?>) param;
            if (!list.isEmpty() && list.get(0) instanceof Long) {
                sb.append(" [数量:").append(list.size()).append("]");
                sb.append(" - ID列表:").append(list);
            }
        }

        // 场景 4：单条删除 (Long id)
        else if (param instanceof Long) {
            sb.append(" [ID:").append(param).append("]");
        }

        return sb.toString();
    }
}