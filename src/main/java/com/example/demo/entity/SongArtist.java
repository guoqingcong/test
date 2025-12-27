package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.io.Serializable;

/**
 * 歌曲-歌手关联表（多对多中间表）
 * 对应数据库表：music_song_artist
 */
@Data
@TableName("music_song_artist") // 数据库表名，建议统一前缀（如 music_ 表示音乐模块）
public class SongArtist implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID（自增）
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 歌曲ID（关联 music_song 表的 id）
     */
    private Long songId;

    /**
     * 歌手ID（关联 music_artist 表的 id）
     */
    private Long artistId;

    public SongArtist() {}
    public SongArtist(Long songId, Long artistId) {
        this.songId = songId;
        this.artistId = artistId;
    }
}