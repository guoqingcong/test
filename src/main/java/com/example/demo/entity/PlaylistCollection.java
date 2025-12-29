package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 歌单收藏关联实体
 */
@Data
@TableName("music_playlist_collect")
public class PlaylistCollection implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 歌单ID（主键，自增）
     */
    @TableId(type = IdType.AUTO) // 主键策略：自增
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 歌单ID
     */
    private Long playlistId;

    /**
     * 收藏时间
     */
    private LocalDateTime createTime;
}
