package com.example.demo.dao;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.demo.entity.Playlist;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.springframework.data.repository.query.Param;

import java.util.List;

@Mapper
public interface PlaylistMapper extends BaseMapper<Playlist> {
    /**
     * 通过中间表查询用户收藏的歌单
     */
    @Select("SELECT p.* FROM music_playlist p " +
            "INNER JOIN music_playlist_collect c ON p.id = c.playlist_id " +
            "WHERE c.user_id = #{userId}")
    List<Playlist> getCollectedPlaylists(@Param("userId") Long userId);

    // 自定义联表分页查询：关联user表，查询userName，支持title/tags关键词模糊查询
    @Select("SELECT p.*, u.nickname AS userName " +
            "FROM music_playlist p " + // 关键：为表指定别名 p，与后续条件中的别名一致
            "LEFT JOIN sys_user u ON p.user_id = u.id " +
            "WHERE p.title LIKE CONCAT('%', #{keyword}, '%') " +
            "OR p.tags LIKE CONCAT('%', #{keyword}, '%')")
    IPage<Playlist> selectPlaylistWithUserName(
            Page<Playlist> page,
            @Param("keyword") String keyword
    );

    @Select("SELECT p.*, COUNT(ps.song_id) as songCount " +
            "FROM music_playlist p " +
            "JOIN music_playlist_collect c ON p.id = c.playlist_id " +
            "LEFT JOIN music_playlist_song ps ON p.id = ps.playlist_id " +
            "WHERE c.user_id = #{userId} " +
            "GROUP BY p.id " +
            "ORDER BY c.create_time DESC")
    List<Playlist> selectCollectedPlaylists(Long userId);
}