package com.example.demo.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import com.example.demo.entity.PlaylistCollection;
import org.apache.ibatis.annotations.Mapper;

/**
 * 歌单收藏 Mapper 接口
 */
@Mapper
public interface PlaylistCollectionMapper extends BaseMapper<PlaylistCollection> {
    // 基础的增删改查由 BaseMapper 提供
}