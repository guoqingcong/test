package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 歌单-歌曲关联实体
 * 对应数据库表：music_playlist_song
 */
@Data
@TableName("music_playlist_song")
public class PlaylistSong implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 歌单ID
     */
    @TableField("playlist_id")
    private Long playlistId;

    /**
     * 歌曲ID
     */
    @TableField("song_id")
    private Long songId;

    /**
     * 排序值（默认0，数值越小越靠前）
     */
    @TableField("sort_order")
    private Integer sortOrder;


    /**
     * 添加时间
     */
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    // 构造器（便捷创建）
    public PlaylistSong(Long playlistId, Long songId) {
        this.playlistId = playlistId;
        this.songId = songId;
        this.sortOrder = 0; // 默认排序
    }

    public PlaylistSong() {}
}
