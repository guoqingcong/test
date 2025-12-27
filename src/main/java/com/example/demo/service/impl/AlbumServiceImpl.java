package com.example.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.demo.dao.AlbumMapper;
import com.example.demo.dao.AlbumSongMapper;
import com.example.demo.dao.ArtistMapper;
import com.example.demo.dao.SongMapper;
import com.example.demo.entity.Album;
import com.example.demo.entity.AlbumSong;
import com.example.demo.entity.Song;
import com.example.demo.service.AlbumService;
import com.example.demo.service.dto.AlbumDetailVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class AlbumServiceImpl extends ServiceImpl<AlbumMapper, Album> implements AlbumService {

    @Autowired
    private SongMapper songMapper;

    @Autowired
    private AlbumSongMapper albumSongMapper;

    @Autowired
    private ArtistMapper artistMapper;

    /**
     * 简单的关键词搜索 (用于下拉框)
     */
    @Override
    public List<Album> searchAlbums(String keyword) {
        QueryWrapper<Album> query = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            query.like("name", keyword);
        }
        // 如果 keyword 为空，这里不加 like 条件，直接查前 20 条作为默认推荐
        query.last("LIMIT 20");
        return this.list(query);
    }

    /**
     * 分页查询
     */
    @Override
    public IPage<Album> getAlbumPage(int page, int size, String keyword) {
        Page<Album> albumPage = new Page<>(page, size);
        QueryWrapper<Album> query = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            query.like("name", keyword);
        }
        query.orderByDesc("create_time");
        return this.page(albumPage, query);
    }

    /**
     * 级联删除：删除专辑时，需要清理关联关系
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean removeAlbumById(Long id) {
        // 1. 删除中间表 music_album_song 中的关联记录
        albumSongMapper.delete(new QueryWrapper<AlbumSong>().eq("album_id", id));

        // 2. 🔥 重要：清理歌曲表 music_song 中的冗余字段
        // 注意：由于 album_id 现在是 JSON 格式，这里需要使用 MySQL 的 JSON 函数进行清理
        // 简单处理逻辑：将关联了该专辑的歌曲，其 album_id 设为 NULL 或从数组中移除
        // 这里提供一个简单的 SQL 更新示例
        songMapper.update(null, new UpdateWrapper<Song>()
                .apply("JSON_CONTAINS(album_id, {0})", String.valueOf(id))
                .set("album_id", null)
                .set("album_name", null));



        // 3. 删除专辑主表
        return this.removeById(id);
    }



    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(Album entity) {
        syncArtistNames(entity); // 保存前同步
        return super.save(entity);
    }

    // 3. 重写更新方法
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateById(Album entity) {
        syncArtistNames(entity); // 更新前同步
        return super.updateById(entity);
    }

    // 4. 提取公共同步逻辑
    private void syncArtistNames(Album album) {
        // 检查是否有歌手 ID
        if (album.getArtistId() != null && !album.getArtistId().isEmpty()) {
            // 根据 ID 批量查询歌手名
            List<com.example.demo.entity.Artist> artists = artistMapper.selectBatchIds(album.getArtistId());
            List<String> names = artists.stream()
                    .map(com.example.demo.entity.Artist::getName)
                    .collect(java.util.stream.Collectors.toList());
            // 填充冗余 JSON 字段
            album.setArtistName(names);
        } else {
            // 确保数据库中存的是 [] 而不是 null
            album.setArtistName(java.util.Collections.emptyList());
        }
    }


    @Override
    public AlbumDetailVO getAlbumDetail(Long albumId) {
        AlbumDetailVO vo = new AlbumDetailVO();
        Album album = this.getById(albumId);
        if (album == null) throw new RuntimeException("专辑不存在");
        vo.setAlbum(album);

        // 1. 获取当前专辑歌曲 (MariaDB 语法适配)
        vo.setSongs(songMapper.selectList(new QueryWrapper<Song>()
                .apply("JSON_CONTAINS(album_id, {0})", String.valueOf(albumId))
                .eq("status", 1)));

        // 2. 获取该歌手的其他专辑
        if (album.getArtistId() != null && !album.getArtistId().isEmpty()) {
            Long primaryArtistId = album.getArtistId().get(0); // 取主歌手

            vo.setOtherAlbums(this.list(new QueryWrapper<Album>()
                    .apply("JSON_CONTAINS(artist_id, {0})", String.valueOf(primaryArtistId))
                    .ne("id", albumId) // 排除当前专辑
                    .last("LIMIT 5"))); // 推荐5个
        }

        return vo;
    }
}
