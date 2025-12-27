package com.example.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.demo.entity.Banner;
import com.example.demo.dao.BannerMapper;
import com.example.demo.service.BannerService;
import com.example.demo.service.dto.BannerQueryDTO;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class BannerServiceImpl extends ServiceImpl<BannerMapper, Banner> implements BannerService {

    @Override
    public Page<Banner> queryBanners(BannerQueryDTO query) {
        // 1. 构建分页对象
        Page<Banner> page = new Page<>(query.getPage(), query.getSize());

        // 2. 构建查询条件
        QueryWrapper<Banner> wrapper = new QueryWrapper<>();

        if (StringUtils.hasText(query.getTitle())) {
            wrapper.like("title", query.getTitle());
        }
        if (query.getStatus() != null) {
            wrapper.eq("status", query.getStatus());
        }

        // 默认按权重降序，权重相同按时间倒序
        wrapper.orderByDesc("sort_order", "create_time");

        return this.page(page, wrapper);
    }

    @Override
    public void createBanner(Banner banner) {

        // 设置默认逻辑：新增时默认上架
        if (banner.getStatus() == null) {
            banner.setStatus(1);
        }
        // 如果没有排序值，默认为0
        if (banner.getSortOrder() == null) {
            banner.setSortOrder(0);
        }

        if (banner.getImageUrl() == null || banner.getImageUrl().isEmpty()) {
            throw new IllegalArgumentException("图片地址不能为空");
        }
        this.save(banner);

    }

    @Override
    public void updateStatus(Long id, Integer status) {
        Banner banner = new Banner();
        banner.setId(id);
        banner.setStatus(status);
        this.updateById(banner);


    }
}