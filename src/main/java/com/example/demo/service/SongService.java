package com.example.demo.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.demo.entity.Song;
import com.example.demo.service.dto.RankListVO;
import com.example.demo.service.dto.SongExcelVO;
import com.example.demo.service.dto.SongQueryDTO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.Serializable;
import java.util.Collection;
import java.util.List;

public interface SongService extends IService<Song> {
    // 继承 IService 后，自动拥有了 page(), save(), updateBatchById() 等方法
    void batchAudit(List<Long> ids, Integer status, String remark);
    /**
     * 分页查询歌曲列表
     * @param query 查询条件 DTO
     * @return 分页结果
     */
    Page<Song> querySongs(SongQueryDTO query);

    void importSongs(MultipartFile file) throws IOException;
    // 获取所有歌曲并转换为ExcelVO列表
    void exportSongs(HttpServletResponse response) throws IOException;
    boolean removeById(Serializable id);
    boolean removeBatchByIds(Collection<?> list);

    /**
     * 🔥 新增：保存或更新歌曲（包含歌手关联关系）
     */
    void saveSongWithArtists(Song song);

    /**
     * 生成并下载歌曲导入模板
     */
    void downloadTemplate(HttpServletResponse response) throws IOException;

    void importSongsAsync(File tempFile, String taskId);

    List<Song> getNewSongs(String area);

    RankListVO getRankList(String type);

    void incrementSongPlayCount(Long id, Long uid, String ip);



//    List<Song> getRankList(String type);

}