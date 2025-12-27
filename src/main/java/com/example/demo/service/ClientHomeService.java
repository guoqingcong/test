package com.example.demo.service;

import java.util.Map;

public interface ClientHomeService {
    /**
     * 获取C端首页聚合数据 (轮播图、新歌、热歌)
     * @return Map数据
     */
    Map<String, Object> getHomeData();
}