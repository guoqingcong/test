package com.example.demo.controller;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.demo.common.annotation.LogOperation;
import com.example.demo.entity.Album;
import com.example.demo.entity.Artist;
import com.example.demo.entity.Song;
import com.example.demo.service.*;
import com.example.demo.service.dto.ArtistQueryDTO;
import com.example.demo.service.dto.BatchAuditDTO;
import com.example.demo.service.dto.SongExcelVO;
import com.example.demo.service.dto.SongQueryDTO;
import com.example.demo.utils.Result;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/admin")
public class AdminContentController {

    @Autowired
    private SongService songService;

    // 注入 UserService，用于统计用户总数
    @Autowired
    private UserService userService;

    @Autowired
    private AdminService adminService;

    @Autowired
    private ArtistService artistService;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private AlbumService albumService;

    /**
     * 1. 获取歌曲列表
     */
    @GetMapping("/songs")
    public Result<Page<Song>> listSongs(SongQueryDTO query) {
        // 逻辑已下沉到 Service
        return Result.success(songService.querySongs(query));
    }

    /**
     * 2. 批量审核歌曲
     */
    @LogOperation(module = "歌曲管理", operation = "批量审核")
    @PutMapping("/songs/audit")
    public Result<String> batchAudit(@RequestBody BatchAuditDTO dto) {
        if (dto.getIds() == null || dto.getIds().isEmpty()) {
            return Result.error("请选择至少一首歌曲");
        }
        songService.batchAudit(dto.getIds(), dto.getStatus(), dto.getRemark());
        return Result.success("批量操作成功");
    }

    /**
     * 3. 数据看板概览
     */
    @GetMapping("/stats")
    public Result<Map<String, Object>> getDashboardStats() {
        return Result.success(adminService.getDashboardStats());
    }

    /**
     * 3. 新增歌曲
     */
    @LogOperation(module = "歌曲管理", operation = "上传新歌")
    @PostMapping("/songs")
    public Result<String> addSong(@RequestBody Song song) {
        // 默认状态为 1 (已发布) 或者 0 (待审核)
        if (song.getStatus() == null) song.setStatus(1);
//        songService.save(song);
        songService.saveSongWithArtists(song);
        return Result.success("歌曲上传成功");
    }

    /**
     * 4. 更新歌曲信息 (编辑 / 单条下架)
     */
    @LogOperation(module = "歌曲管理", operation = "更新歌曲状态")
    @PutMapping("/songs")
    public Result<String> updateSong(@RequestBody Song song) {
//        songService.updateById(song);
        songService.saveSongWithArtists(song);
        return Result.success("更新成功");
    }

    /**
     * 5. 删除歌曲 (物理删除或逻辑删除，这里演示逻辑删除)
     */
    @LogOperation(module = "歌曲管理", operation = "删除歌曲")
    @DeleteMapping("/songs/{id}")
    public Result<String> deleteSong(@PathVariable Long id) {
        songService.removeById(id); // 如果配置了 @TableLogic 则为逻辑删除
        return Result.success("删除成功");
    }


    /**
     * 8. 批量删除歌曲
     */
    @LogOperation(module = "歌曲管理", operation = "批量删除")
    @DeleteMapping("/songs/batch")
    public Result<String> deleteBatchSongs(@RequestBody List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("未选择歌曲");
        }
        songService.removeBatchByIds(ids); // MyBatis-Plus 自带方法
        return Result.success("删除成功");
    }


    /**
     * 6. 搜索歌手 (用于添加歌曲时的下拉联想)
     */
    @GetMapping("/artists/search")
    public Result<List<Artist>> searchArtists(@RequestParam String keyword) {
        // 逻辑已下沉到 Service
        return Result.success(artistService.searchArtists(keyword));
    }

    /**
     * 7. 批量导入歌曲 (支持 Excel/CSV)
     */
//    @PostMapping("/songs/import")
//    public Result<String> importSongs(@RequestParam("file") MultipartFile file) {
//        try {
//            songService.importSongs(file);
//            return Result.success("导入成功");
//        } catch (IOException e) {
//            return Result.error("文件解析失败: " + e.getMessage());
//        } catch (Exception e) {
//            return Result.error("导入出错: " + e.getMessage());
//        }
//    }

    @PostMapping("/songs/import")
    public Result<String> importSongs(@RequestParam("file") MultipartFile file) throws IOException {
        // 1. 生成任务ID
        String taskId = cn.hutool.core.lang.UUID.fastUUID().toString();

        // 2. 构建临时文件路径
        // 建议使用 File.separator 兼容 Windows/Linux
        String tempDir = System.getProperty("user.dir") + File.separator + "temp" + File.separator + "excel";
        File dir = new File(tempDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        // 3. 保存文件 (转存)
        // 必须转存！因为 Controller 返回后 MultipartFile 就失效了
        File tempFile = new File(dir, taskId + ".xlsx");
        file.transferTo(tempFile);

        // 4. 启动异步线程
        // 注意：传给 Service 的是这个真实的 File 对象，而不是 MultipartFile
        songService.importSongsAsync(tempFile, taskId);

        // 5. 立即返回任务ID
        // 前端拿到这个 ID 后，开始轮询 /admin/tasks/progress?taskId=xxx
        return Result.success(taskId);
    }


    /**
     * 2. 查询进度接口 (改用 Redis)
     */
    @GetMapping("/tasks/progress")
    public Result<Integer> getTaskProgress(@RequestParam String taskId) {
        String progressKey = "task:progress:" + taskId;
        String errorKey = "task:error:" + taskId;

        // 从 Redis 读取进度
        String percentStr = redisTemplate.opsForValue().get(progressKey);

        if (percentStr == null) {
            return Result.success(0); // 查不到默认为0
        }

        int progress = Integer.parseInt(percentStr);

        // 如果是 -1，说明出错了，去读取错误详情
        if (progress == -1) {
            String errorMsg = redisTemplate.opsForValue().get(errorKey);
            return Result.error(errorMsg != null ? errorMsg : "未知错误");
        }

        return Result.success(progress);
    }


    // 歌曲模板下载
    @GetMapping("/songs/template")
    public void downloadSongTemplate(HttpServletResponse response) throws IOException {
        songService.downloadTemplate(response);
    }

    /**
     * 导出歌曲数据
     */
    @GetMapping("/songs/export")
    public void exportSongs(HttpServletResponse response) throws IOException {
        songService.exportSongs(response);
    }

    /**
     * 导出歌手列表
     */
    @GetMapping("/artists/export")
    public void exportArtists(HttpServletResponse response) throws IOException {
        artistService.exportArtists(response);
    }





    // 1. 获取歌手列表
    @GetMapping("/artists")
    public Result<Page<Artist>> listArtists(ArtistQueryDTO query) {
        return Result.success(artistService.pageArtists(query));
    }

    // 2. 新增歌手
    @LogOperation(module = "歌手管理", operation = "新增歌手")
    @PostMapping("/artists")
    public Result<String> addArtist(@RequestBody Artist artist) {
        artistService.save(artist);
        return Result.success("歌手添加成功");
    }

    // 3. 更新歌手
    @LogOperation(module = "歌手管理", operation = "编辑歌手")
    @PutMapping("/artists")
    public Result<String> updateArtist(@RequestBody Artist artist) {
        artistService.updateById(artist);

        return Result.success("歌手信息更新成功");
    }

    // 4. 删除歌手
    @LogOperation(module = "歌手管理", operation = "删除歌手")
    @DeleteMapping("/artists/{id}")
    public Result<String> deleteArtist(@PathVariable Long id) {
        artistService.removeById(id);
        return Result.success("删除成功");
    }

    /**
     * 5. 批量删除歌手
     */
    @LogOperation(module = "歌手管理", operation = "批量删除")
    @DeleteMapping("/artists/batch")
    public Result<String> deleteBatchArtists(@RequestBody List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error("未选择歌手");
        }

        // 获取 Service 返回的详细结果文本
        String resultMsg = artistService.removeBatchArtists(ids);
        System.out.println("resultMsg"+resultMsg);

        // 这里返回 success，让前端弹出这个消息
        return Result.success(resultMsg);
    }

    /**
     * 批量导入歌手 (异步)
     */
    @LogOperation(module = "歌手管理", operation = "批量导入")
    @PostMapping("/artists/import")
    public Result<String> importArtists(@RequestParam("file") MultipartFile file) throws IOException {
        // 1. 生成任务ID
        String taskId = cn.hutool.core.lang.UUID.fastUUID().toString();

        // 2. 保存临时文件
        String tempPath = System.getProperty("user.dir") + File.separator + "temp" + File.separator + "excel";
        File dir = new File(tempPath);
        if (!dir.exists()) dir.mkdirs();

        File tempFile = new File(dir, taskId + ".xlsx");
        file.transferTo(tempFile);

        // 3. 启动异步
        artistService.importArtistsAsync(tempFile, taskId);

        // 4. 返回 ID
        return Result.success(taskId);
    }

    //  歌手模板下载
    @GetMapping("/artists/template")
    public void downloadArtistTemplate(HttpServletResponse response) throws IOException {
        artistService.downloadTemplate(response);
    }


    /**
     * 专辑远程搜索接口 (支持管理端歌曲编辑时的搜索)
     */
    @GetMapping("/album/search")
    public Result<List<Album>> searchAlbums(@RequestParam(required = false) String keyword) {
        return Result.success(albumService.searchAlbums(keyword));
    }

    /**
     * 获取专辑分页列表 (用于专辑管理页面)
     */
    @GetMapping("/album/list")
    public Result<IPage<Album>> listAlbums(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        return Result.success(albumService.getAlbumPage(page, size, keyword));
    }

    /**
     * 新增专辑
     */
    @PostMapping("/album")
    public Result<Boolean> addAlbum(@RequestBody Album album) {
        return Result.success(albumService.save(album));
    }

    /**
     * 修改专辑
     */
    @PutMapping("/album")
    public Result<Boolean> updateAlbum(@RequestBody Album album) {
        return Result.success(albumService.updateById(album));
    }

    /**
     * 删除专辑
     */
    @DeleteMapping("/album/{id}")
    public Result<Boolean> deleteAlbum(@PathVariable Long id) {
        return Result.success(albumService.removeAlbumById(id));
    }

}