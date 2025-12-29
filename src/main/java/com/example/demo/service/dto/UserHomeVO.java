package com.example.demo.service.dto;

import com.example.demo.entity.Playlist;
import com.example.demo.entity.Song;
import com.example.demo.entity.User;
import lombok.Data;

import java.util.List;

@Data
public class UserHomeVO {
    private User user;                 // 用户基本信息（头像、昵称、等级、统计数）
    private List<SongRankVO> listenRank; // 听歌排行（前10-20首）
    private List<Playlist> createdPlaylists; // 我创建的歌单
    private List<Playlist> collectedPlaylists; // 我收藏的歌单
}

