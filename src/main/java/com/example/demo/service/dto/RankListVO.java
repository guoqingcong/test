package com.example.demo.service.dto;

import com.example.demo.entity.Song;
import lombok.Data;

import java.util.List;

@Data
public class RankListVO {
    private List<Song> songs; // 歌曲列表
    private Long totalPlayCount; // 榜单总播放量
}