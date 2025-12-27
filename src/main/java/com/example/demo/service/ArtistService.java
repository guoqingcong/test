package com.example.demo.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.demo.entity.Album;
import com.example.demo.entity.Artist;
import com.example.demo.service.dto.ArtistDetailVO;
import com.example.demo.service.dto.ArtistQueryDTO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.List;

public interface ArtistService extends IService<Artist> {
    /**
     * 根据关键词搜索歌手（用于下拉联想）
     * @param keyword 关键词
     * @return 匹配的歌手列表（仅包含 id, name, avatar）
     */
    List<Artist> searchArtists(String keyword);

    /**
     * 分页获取歌手列表
     */
    Page<Artist> pageArtists(ArtistQueryDTO query);

    void importArtists(MultipartFile file) throws IOException;
    /**
     * 导出歌手列表到 Excel
     * @param response HTTP响应对象 (用于写入流)
     */
    void exportArtists(HttpServletResponse response) throws IOException;

    /**
     * 生成并下载歌手导入模板
     */
    void downloadTemplate(HttpServletResponse response) throws IOException;

    /**
     * 批量删除歌手 (允许部分成功)
     * @return 操作结果描述
     */
    String removeBatchArtists(List<Long> ids);

    /**
     * 异步批量导入歌手
     * @param tempFile 本地临时文件
     * @param taskId 任务ID
     */
    void importArtistsAsync(File tempFile, String taskId);

    ArtistDetailVO getArtistDetail(Long artistId);

    List<Album> getAlbumsByArtistId(Long artistId);

    List<Artist> getSimilarArtists(Long artistId);
}
