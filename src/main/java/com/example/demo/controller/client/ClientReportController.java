package com.example.demo.controller.client;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.demo.entity.Report;
import com.example.demo.entity.User;
import com.example.demo.service.ReportService;
import com.example.demo.service.UserService;
import com.example.demo.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;


@RestController
@RequestMapping("/api/reports")
public class ClientReportController {

    @Autowired
    private ReportService sysReportService;
    @Autowired
    private UserService userService;

    @PostMapping("/submit")
    public Result<String> submit(@RequestBody Map<String, String> params, @RequestAttribute("uid") Long uid) {
        String commentId = params.get("commentId");
        String reason = params.get("reason");

        // 获取当前举报人的完整信息
        User user = userService.getById(uid);
        if (user == null) return Result.error("用户未登录");

        sysReportService.submitCommentReport(commentId, reason, user);
        return Result.success("举报成功，感谢您的监督");
    }

    @GetMapping("/my")
    public Result<IPage<Report>> getMyReports(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestAttribute("uid") Long uid // 从 Token 拦截器获取当前用户 ID
    ) {
        return Result.success(sysReportService.getMyReports(uid, page, size));
    }
}
