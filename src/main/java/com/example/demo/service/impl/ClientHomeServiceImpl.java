package com.example.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.demo.entity.Banner;
import com.example.demo.entity.Song;
import com.example.demo.service.BannerService;
import com.example.demo.service.ClientHomeService;
import com.example.demo.service.SongService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ClientHomeServiceImpl implements ClientHomeService {

    @Autowired
    private BannerService bannerService;

    @Autowired
    private SongService songService;

    @Override
    public Map<String, Object> getHomeData() {
        Map<String, Object> data = new HashMap<>();

        // 1. 获取轮播图 (状态为上架的，按权重排序)
        QueryWrapper<Banner> bannerQuery = new QueryWrapper<>();
        bannerQuery.eq("status", 1).orderByDesc("sort_order");
        List<Banner> banners = bannerService.list(bannerQuery);
        data.put("banners", banners);

        // 2. 推荐新歌 (已发布，按时间倒序，取前10)
        QueryWrapper<Song> newSongQuery = new QueryWrapper<>();
        newSongQuery.eq("status", 1)
                .orderByDesc("create_time")
                .last("LIMIT 10");
        List<Song> newSongs = songService.list(newSongQuery);
        data.put("newSongs", newSongs);

        // 3. 热门歌曲 (已发布，按播放量倒序，取前10)
        QueryWrapper<Song> hotSongQuery = new QueryWrapper<>();
        hotSongQuery.eq("status", 1)
                .orderByDesc("play_count")
                .last("LIMIT 10");
        List<Song> hotSongs = songService.list(hotSongQuery);
        data.put("hotSongs", hotSongs);

        return data;
    }
}