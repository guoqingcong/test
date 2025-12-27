package com.example.demo.service.dto;

import com.example.demo.entity.Album;
import com.example.demo.entity.Song;
import lombok.Data;

import java.util.List;

@Data
public class AlbumDetailVO {
    private Album album;                // 当前专辑信息
    private List<Song> songs;           // 专辑歌曲列表
    private List<Album> otherAlbums;    // 该歌手的其他专辑
}
