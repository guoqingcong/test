package com.example.demo.service.dto;

import com.example.demo.entity.Album;
import com.example.demo.entity.Artist;
import com.example.demo.entity.Song;
import lombok.Data;

import java.util.List;

@Data
public class ArtistDetailVO {
    private Artist artist;            // 歌手基本信息
    private List<Song> hotSongs;      // 热门作品 (前50首)
    private List<Album> albums;       // 专辑列表
    private List<Artist> similarArtists; // 相似歌手 (可选，可先返回空)
}