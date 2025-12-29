package com.example.demo.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.demo.service.dto.ListenLog;
import com.example.demo.service.dto.UserSongStatsDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.springframework.data.repository.query.Param;

import java.util.List;

@Mapper
public interface ListenLogMapper extends BaseMapper<ListenLog> {
    // 这里可以使用 MyBatis-Plus 提供的标准 CRUD 方法，如 insert()
    @Select("SELECT song_id, COUNT(*) as play_count " +
            "FROM music_listen_log " +
            "WHERE user_id = #{userId} " +
            "AND play_time >= DATE_SUB(NOW(), INTERVAL 7 DAY) " +
            "GROUP BY song_id " +
            "ORDER BY play_count DESC " +
            "LIMIT #{limit}")
    List<UserSongStatsDTO> getWeeklyRank(@Param("userId") Long userId, @Param("limit") int limit);
}
