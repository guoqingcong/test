package com.example.demo.controller.client;

import com.example.demo.service.ClientHomeService;
import com.example.demo.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/client")
public class ClientHomeController {

    @Autowired
    private ClientHomeService clientHomeService;

    @GetMapping("/home")
    public Result<Map<String, Object>> getHomeData() {
        // Controller 极其干净，只负责转发
        return Result.success(clientHomeService.getHomeData());
    }
}