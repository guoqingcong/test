package com.example.demo.controller.client;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.demo.service.ArtistService;
import com.example.demo.service.PlaylistService;
import com.example.demo.service.SearchService;
import com.example.demo.service.SongService;
import com.example.demo.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;


@RestController
@RequestMapping("/api/client/search")
public class ClientSearchController {

    @Autowired
    private SearchService searchService;

    /**
     * 主搜索接口
     */
    @GetMapping
    public Result<IPage<?>> search(@RequestParam String keyword, @RequestParam String type,
                                   @RequestParam(defaultValue="1") int page, @RequestParam(defaultValue="20") int size) {
        return Result.success(searchService.search(keyword, type, page, size));
    }


    /**
     * 实时建议接口
     */
    @GetMapping("/suggest")
    public Result<Map<String, Object>> suggest(@RequestParam String keyword) {
        return Result.success(searchService.getSuggest(keyword));
    }
}
