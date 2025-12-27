package com.example.demo.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.demo.entity.SongArtist;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SongArtistMapper extends BaseMapper<SongArtist> {}
// 对应的实体类 SongArtist (id, songId, artistId) 请自行创建
