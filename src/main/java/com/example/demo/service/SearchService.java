package com.example.demo.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.demo.entity.*;

import java.util.List;
import java.util.Map;

public interface SearchService {
    IPage<?> search(String keyword, String type, int page, int size);

    Map<String, Object> getSuggest(String keyword);
//    IPage<Object> search(String keyword, String type, Page<?> page);

//    IPage<?> search(String keyword, String type, Page<?> page);

    // 全量搜索
//    IPage<Song> searchSongs(String keyword, Page<Song> page);
//
//
//
//    IPage<Album> searchAlbums(String keyword, Page<Album> page);
//
//    IPage<Song> searchLyrics(String keyword, Page<Song> page);
//
//    IPage<Playlist> searchPlaylists(String keyword, Page<Playlist> page);
//    IPage<Artist> searchArtists(String keyword, Page<Artist> page);
//
//
//
//    IPage<User> searchUsers(String keyword, Page<User> page);
//
//    IPage<?> search(String keyword, String type, int page, int size);
//
//    Map<String, Object> getSuggest(String keyword);

    // 搜索建议
//    List<Song> getSuggestSongs(String keyword, int limit);
//    List<Artist> getSuggestArtists(String keyword, int limit);
}