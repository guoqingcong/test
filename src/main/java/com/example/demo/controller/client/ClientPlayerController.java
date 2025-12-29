package com.example.demo.controller.client;

import com.example.demo.entity.PlayQueue;
import com.example.demo.service.ClientPlayerService;
import com.example.demo.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/client/player")
public class ClientPlayerController {

    @Autowired
    private ClientPlayerService playerService;

    // 拉取云端队列
    @GetMapping("/sync")
    public Result<PlayQueue> getQueue(@RequestAttribute(name = "uid", required = false) Long uid) {
        return Result.success(playerService.getQueue(uid));
    }

    // 上传同步队列
    @PostMapping("/sync")
    public Result<String> syncQueue(@RequestBody PlayQueue dto, @RequestAttribute(name = "uid", required = false) Long uid) {
        playerService.syncQueue(uid, dto.getQueueData(), dto.getCurrentId());
        return Result.success("同步成功");
    }
}
