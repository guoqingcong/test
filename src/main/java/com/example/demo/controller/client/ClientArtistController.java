package com.example.demo.controller.client;

import com.example.demo.entity.Album;
import com.example.demo.service.ArtistService;
import com.example.demo.service.dto.ArtistDetailVO;
import com.example.demo.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/client/artist")
public class ClientArtistController {

    @Autowired
    private ArtistService artistService;

    /**
     * 获取歌手详情页完整数据
     * 匹配前端: /artist/{id}
     */
    @GetMapping("/{id}")
    public Result<ArtistDetailVO> getArtistDetail(@PathVariable Long id) {
        return Result.success(artistService.getArtistDetail(id));
    }

    /**
     * 单独获取歌手专辑列表 (用于分页或点击所有专辑页签)
     */
    @GetMapping("/{id}/albums")
    public Result<List<Album>> getArtistAlbums(@PathVariable Long id) {
        return Result.success(artistService.getAlbumsByArtistId(id));
    }
}
