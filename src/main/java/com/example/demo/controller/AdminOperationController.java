package com.example.demo.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.demo.common.annotation.LogOperation;
import com.example.demo.entity.Banner;
import com.example.demo.service.BannerService;
import com.example.demo.service.dto.BannerQueryDTO;
import com.example.demo.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/operation")
public class AdminOperationController {

    @Autowired
    private BannerService bannerService;

    /**
     * 1. 获取列表 (查询逻辑已下沉)
     */
    @GetMapping("/banners")
    public Result<Page<Banner>> listBanners(BannerQueryDTO query) {
        return Result.success(bannerService.queryBanners(query));
    }

    /**
     * 2. 新增 (默认值逻辑已下沉)
     */
    @LogOperation(module = "运营管理", operation = "新增轮播图")
    @PostMapping("/banners")
    public Result<String> addBanner(@RequestBody Banner banner) {
        bannerService.createBanner(banner);
        return Result.success("添加成功");
    }

    /**
     * 3. 编辑 (直接调用 MP 的 updateById)
     */
    @LogOperation(module = "运营管理", operation = "编辑轮播图")
    @PutMapping("/banners")
    public Result<String> updateBanner(@RequestBody Banner banner) {
        bannerService.updateById(banner);
        return Result.success("更新成功");
    }

    /**
     * 4. 修改状态 (对象构建逻辑已下沉)
     */
    @LogOperation(module = "运营管理", operation = "修改轮播图状态")
    @PutMapping("/banners/{id}/status")
    public Result<String> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        bannerService.updateStatus(id, status);
        return Result.success("状态更新成功");
    }

    /**
     * 5. 删除 (直接调用 MP 的 removeById)
     */
    @LogOperation(module = "运营管理", operation = "删除轮播图")
    @DeleteMapping("/banners/{id}")
    public Result<String> deleteBanner(@PathVariable Long id) {
        bannerService.removeById(id);
        return Result.success("删除成功");
    }
}