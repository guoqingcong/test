package com.example.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.demo.dao.*;
import com.example.demo.entity.*;
import com.example.demo.service.SearchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ClientSearchServiceImpl implements SearchService {

    @Autowired private SongMapper songMapper;
    @Autowired private PlaylistMapper playlistMapper;
    @Autowired private ArtistMapper artistMapper;
    @Autowired private AlbumMapper albumMapper;
    @Autowired private UserMapper userMapper;

//    @Override
//    public IPage<Song> searchSongs(String keyword, Page<Song> page) {
//        QueryWrapper<Song> query = new QueryWrapper<>();
//        // 匹配标题 或者 JSON数组中的歌手名
//        // 使用 JSON_SEARCH 进行模糊匹配
//        query.and(q -> q.like("title", keyword)
//                .or()
//                .apply("JSON_SEARCH(artist_name, 'one', {0}) IS NOT NULL", "%" + keyword + "%"));
//
//        query.orderByDesc("play_count");
//        return songMapper.selectPage(page, query);
//    }
//
//    @Override
//    public IPage<Playlist> searchPlaylists(String keyword, Page<Playlist> page) {
//        QueryWrapper<Playlist> query = new QueryWrapper<>();
//        // 匹配标题 或者 JSON对象中的标签
//        query.and(q -> q.like("title", keyword)
//                .or()
//                .like("tags", keyword)); // JSON字段也可以直接用like做简单模糊匹配
//
//        return playlistMapper.selectPage(page, query);
//    }
//
//    @Override
//    public IPage<Artist> searchArtists(String keyword, Page<Artist> page) {
//        QueryWrapper<Artist> query = new QueryWrapper<>();
//        query.like("name", keyword);
//        return artistMapper.selectPage(page, query);
//    }
//
//    @Override
//    public List<Song> getSuggestSongs(String keyword, int limit) {
//        QueryWrapper<Song> query = new QueryWrapper<>();
//        query.select("id", "title", "artist_name", "cover") // 建议接口只需要轻量数据
//                .like("title", keyword)
//                .last("LIMIT " + limit);
//        return songMapper.selectList(query);
//    }
//
//    @Override
//    public List<Artist> getSuggestArtists(String keyword, int limit) {
//        QueryWrapper<Artist> query = new QueryWrapper<>();
//        query.like("name", keyword).last("LIMIT " + limit);
//        return artistMapper.selectList(query);
//    }

    /**
     * 主搜索入口：根据类型分发到具体的私有处理函数
     */
    @Override
    public IPage<?> search(String keyword, String type, int page, int size) {
        switch (type) {
            case "songs":     return searchSongs(keyword, page, size);
            case "artists":   return searchArtists(keyword, page, size);
            case "albums":    return searchAlbums(keyword, page, size);
            case "lyrics":    return searchLyrics(keyword, page, size);
            case "playlists": return searchPlaylists(keyword, page, size);
            case "users":     return searchUsers(keyword, page, size);
            default:          return new Page<>();
        }
    }

    /**
     * 下拉建议入口：组合各个维度的精简查询结果
     */
    @Override
    public Map<String, Object> getSuggest(String keyword) {
        Map<String, Object> res = new HashMap<>();
        res.put("songs",     getSuggestSongs(keyword, 4));
        res.put("artists",   getSuggestArtists(keyword, 3));
        res.put("albums",    getSuggestAlbums(keyword, 2));
        res.put("playlists", getSuggestPlaylists(keyword, 2));
        return res;
    }

    // ================= 1. 全量搜索分函数实现 =================

    private IPage<Song> searchSongs(String keyword, int page, int size) {
        return songMapper.selectPage(new Page<>(page, size),
                new QueryWrapper<Song>().and(q -> q.like("title", keyword)
                                .or().apply("JSON_SEARCH(artist_name, 'one', {0}) IS NOT NULL", "%" + keyword + "%"))
                        .orderByDesc("play_count"));
    }

    private IPage<Artist> searchArtists(String keyword, int page, int size) {
        return artistMapper.selectPage(new Page<>(page, size),
                new QueryWrapper<Artist>().like("name", keyword));
    }

    private IPage<Album> searchAlbums(String keyword, int page, int size) {
        return albumMapper.selectPage(new Page<>(page, size),
                new QueryWrapper<Album>().like("name", keyword));
    }

    private IPage<Song> searchLyrics(String keyword, int page, int size) {
        // 歌词搜索返回的是包含该歌词的歌曲列表
        return songMapper.selectPage(new Page<>(page, size),
                new QueryWrapper<Song>().like("lyrics", keyword));
    }

    private IPage<Playlist> searchPlaylists(String keyword, int page, int size) {
        return playlistMapper.selectPlaylistWithUserName(new Page<>(page, size), keyword);
    }

    private IPage<User> searchUsers(String keyword, int page, int size) {
        // 1. 先正常查询分页数据
        IPage<User> userPage = userMapper.selectPage(new Page<>(page, size),
                new QueryWrapper<User>().like("nickname", keyword));

        // 2. 遍历分页结果，手动置空密码（关键步骤）
        if (userPage.getRecords() != null && !userPage.getRecords().isEmpty()) {
            userPage.getRecords().forEach(user -> {
                user.setPassword(null); // 置为null 或 user.setPassword("");
            });
        }

        // 3. 返回置空密码后的分页对象
        return userPage;
    }

    // ================= 2. 搜索建议分函数实现 =================

    private List<Song> getSuggestSongs(String keyword, int limit) {
        return songMapper.selectList(new QueryWrapper<Song>()
                .select("id", "title", "artist_name") // 仅查必要字段
                .like("title", keyword)
                .last("LIMIT " + limit));
    }

    private List<Artist> getSuggestArtists(String keyword, int limit) {
        return artistMapper.selectList(new QueryWrapper<Artist>()
                .select("id", "name")
                .like("name", keyword)
                .last("LIMIT " + limit));
    }

    private List<Album> getSuggestAlbums(String keyword, int limit) {
        return albumMapper.selectList(new QueryWrapper<Album>()
                .select("id", "name", "cover")
                .like("name", keyword)
                .last("LIMIT " + limit));
    }

    private List<Playlist> getSuggestPlaylists(String keyword, int limit) {
        return playlistMapper.selectList(new QueryWrapper<Playlist>()
                .select("id", "title")
                .like("title", keyword)
                .last("LIMIT " + limit));
    }
}
