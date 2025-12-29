package com.example.demo.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.demo.entity.Song;
import com.example.demo.service.dto.SongRankVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;
import org.springframework.data.repository.query.Param;

import java.util.List;

@Mapper
public interface SongMapper extends BaseMapper<Song> {
    // MyBatis-Plus 会自动实现基础 SQL，这里留空即可
    @Update("UPDATE music_song SET play_count = #{count} WHERE id = #{id}")
    int updatePlayCount(@Param("id") Long id, @Param("count") Long count);

    List<SongRankVO> getUserListenRank(Long userId);
}