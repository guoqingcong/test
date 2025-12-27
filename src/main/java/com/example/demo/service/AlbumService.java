package com.example.demo.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.demo.entity.Album;
import com.example.demo.service.dto.AlbumDetailVO;

import java.util.List;

public interface AlbumService extends IService<Album> {
    List<Album> searchAlbums(String keyword);
    IPage<Album> getAlbumPage(int page, int size, String keyword);
    boolean removeAlbumById(Long id);

    AlbumDetailVO getAlbumDetail(Long albumId);
}
