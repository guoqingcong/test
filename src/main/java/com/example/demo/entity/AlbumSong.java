package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 歌曲与专辑关联实体
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("music_album_song")
public class AlbumSong {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long albumId;

    private Long songId;

    private LocalDateTime createTime;

    // 方便在 Service 中直接 new AlbumSong(albumId, songId)
    public AlbumSong(Long albumId, Long songId) {
        this.albumId = albumId;
        this.songId = songId;
        this.createTime = LocalDateTime.now();
    }
}