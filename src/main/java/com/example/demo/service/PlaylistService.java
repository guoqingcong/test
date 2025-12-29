package com.example.demo.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.demo.entity.Playlist;
import com.example.demo.utils.Result;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

public interface PlaylistService extends IService<Playlist> {
    /**
     * 获取指定用户的歌单列表
     */
    List<Playlist> getMyPlaylists(Long userId);

    /**
     * 创建歌单
     */
//    void createPlaylist(Playlist playlist, Long userId);

    // 2. 创建歌单
    void createPlaylist(String title, Long userId);

    // 3. 添加歌曲到歌单
    @Transactional(rollbackFor = Exception.class)
    void addSongToPlaylist(Long playlistId, Long songId, Long userId);

    // 4. 获取歌单详情（包含歌曲）
    Map<String, Object> getPlaylistDetail(Long playlistId, Long currentUid);

    /**
     * 更新歌单信息 (标题、封面、简介)
     * @param playlist 包含要修改的字段
     * @param userId 当前操作的用户ID (用于鉴权)
     */
    void updatePlaylistInfo(Playlist playlist, Long userId);

    /**
     * 批量添加歌曲到歌单
     */
    void addSongsToPlaylist(Long playlistId, List<Long> songIds, Long userId);

    /**
     * 删除歌单 (需鉴权)
     */
    void deletePlaylist(Long playlistId, Long userId);

    /**
     * 从歌单移除歌曲
     */
    void removeSongFromPlaylist(Long playlistId, Long songId, Long userId);

    /**
     * 增加歌单播放量 (防刷)
     * @param playlistId 歌单ID
     * @param userId 用户ID (游客传null)
     * @param ip 客户端IP (用于游客防刷)
     */
    void incrementPlayCount(Long playlistId, Long userId, String ip);

    // 定义搜索方法
    Page<Playlist> search(Integer page, Integer size, String paramsJson, String sort);

    List<Playlist> getRecommendPlaylists(Integer limit);


    @Transactional
    Result<String> collectPlaylist(Long playlistId, Long uid);
    List<Playlist> getCollectedPlaylists(Long userId) ;
}