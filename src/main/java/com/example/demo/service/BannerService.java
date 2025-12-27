package com.example.demo.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.demo.entity.Banner;
import com.example.demo.service.dto.BannerQueryDTO;

public interface BannerService extends IService<Banner> {
    /**
     * 分页查询轮播图
     */
    Page<Banner> queryBanners(BannerQueryDTO query);

    /**
     * 新增轮播图
     */
    void createBanner(Banner banner);

    /**
     * 修改轮播图状态 (上架/下架)
     */
    void updateStatus(Long id, Integer status);
}