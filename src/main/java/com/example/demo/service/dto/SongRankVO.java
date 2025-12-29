package com.example.demo.service.dto;

import com.example.demo.entity.Song;
import lombok.Data;

@Data
public class SongRankVO {
    private Song song;
    private Integer playCount; // 该用户播放该歌曲的次数
}
