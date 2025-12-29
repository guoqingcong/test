package com.example.demo.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.demo.entity.UserSongStats;
import com.example.demo.service.dto.UserSongStatsDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.springframework.data.repository.query.Param;

import java.util.List;

@Mapper
public interface UserSongStatsMapper extends BaseMapper<UserSongStats> {

    // 原子性更新：如果(user, song)组合已存在则次数+1，不存在则插入
    @Update("INSERT INTO music_user_song_stats (user_id, song_id, play_count, last_listen_time) " +
            "VALUES (#{userId}, #{songId}, 1, NOW()) " +
            "ON DUPLICATE KEY UPDATE play_count = play_count + 1, last_listen_time = NOW()")
    void upsertStats(@Param("userId") Long userId, @Param("songId") Long songId);


    @Select("SELECT song_id, play_count FROM music_user_song_stats WHERE user_id = #{userId} ORDER BY play_count DESC LIMIT #{limit}")
    List<UserSongStatsDTO> getAllTimeRank(@Param("userId") Long userId, @Param("limit") int limit);
}
