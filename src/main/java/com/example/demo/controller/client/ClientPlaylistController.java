package com.example.demo.controller.client;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.demo.entity.Playlist;
import com.example.demo.service.PlaylistService;
import com.example.demo.service.dto.AddSongDTO;
import com.example.demo.utils.Result;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/client/playlist")
public class ClientPlaylistController {

    @Autowired
    private PlaylistService playlistService;

    // 获取我的所有歌单
    @GetMapping("/my")
    public Result<List<Playlist>> getMyPlaylists(@RequestAttribute(name = "uid", required = false) Long uid) {
        return Result.success(playlistService.getMyPlaylists(uid));
    }

    @GetMapping("/collected")
    public Result getCollectedPlaylists(@RequestAttribute("uid") Long uid) {
        // 假设从 Session 或 Token 获取当前登录用户 ID
        Long userId = uid;
        List<Playlist> list = playlistService.getCollectedPlaylists(userId);
        return Result.success(list);
    }

    // 新建歌单
    @PostMapping("/create")
    public Result<String> create(@RequestBody Map<String, String> params, @RequestAttribute(name = "uid", required = false) Long uid) {
        String title = params.get("title");
        if (!StringUtils.hasText(title)) return Result.error("标题不能为空");
        playlistService.createPlaylist(title, uid);
        return Result.success("创建成功");
    }

//    // 添加歌曲到歌单
//    @PostMapping("/add-song")
//    public Result<String> addSong(@RequestBody Map<String, Long> params, @RequestAttribute("uid") Long uid) {
//        Long playlistId = params.get("playlistId");
//        Long songId = params.get("songId");
//        playlistService.addSongToPlaylist(playlistId, songId, uid);
//        return Result.success("已收藏到歌单");
//    }

    /**
     * 添加歌曲到歌单 (支持批量)
     */
    @PostMapping("/add-song")
    public Result<String> addSongs(@RequestBody AddSongDTO dto, @RequestAttribute(name = "uid", required = false) Long uid) {
        if (dto.getPlaylistId() == null || dto.getSongIds() == null || dto.getSongIds().isEmpty()) {
            return Result.error("参数错误");
        }

        // 调用 Service 批量添加方法
        playlistService.addSongsToPlaylist(dto.getPlaylistId(), dto.getSongIds(), uid);

        return Result.success("已收藏到歌单");
    }

    // 获取歌单详情
    @GetMapping("/{id}")
    public Result<Map<String, Object>> getPlaylistDetail(@PathVariable Long id,
                                                         @RequestAttribute(value = "uid", required = false) Long uid) {
        // 这里暂时不校验 uid，允许公开访问歌单（或者你可以加逻辑判断私有歌单）
        return Result.success(playlistService.getPlaylistDetail(id, uid));
    }


    /**
     * 更新歌单信息 (改名、换封面)
     */
    @PostMapping("/update")
    public Result<String> updatePlaylist(
            @RequestBody Playlist playlist,
            @RequestAttribute("uid") Long uid
    ) {
        if (playlist.getId() == null) {
            return Result.error("歌单ID不能为空");
        }

        // 调用 Service，传入 uid 进行鉴权
        playlistService.updatePlaylistInfo(playlist, uid);

        return Result.success("更新成功");
    }

    /**
     * 删除歌单
     */
    @DeleteMapping("/{id}")
    public Result<String> deletePlaylist(@PathVariable Long id, @RequestAttribute(name = "uid", required = false) Long uid) {
        playlistService.deletePlaylist(id, uid);
        return Result.success("删除成功");
    }

    /**
     * 移除歌单中的歌曲
     */
    @PostMapping("/remove-song")
    public Result<String> removeSong(@RequestBody Map<String, Long> params, @RequestAttribute(name = "uid", required = false) Long uid) {
        Long playlistId = params.get("playlistId");
        Long songId = params.get("songId");

        if (playlistId == null || songId == null) {
            return Result.error("参数错误");
        }

        playlistService.removeSongFromPlaylist(playlistId, songId, uid);
        return Result.success("已移除");
    }


    @GetMapping("/list")
    public Result<Page<Playlist>> getPlaylistList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            // 🔥 核心修改：接收 JSON 字符串 params，例如：{"语种":"华语", "风格":"流行"}
            @RequestParam(required = false) String params,
            @RequestParam(defaultValue = "latest") String sort
    ) {
        Page<Playlist> result = playlistService.search(page, size, params, sort);
        return Result.success(result);
    }


    /**
     * 增加播放量
     */
    @PostMapping("/{id}/play")
    public Result<String> incrementPlayCount(
            @PathVariable Long id,
            @RequestAttribute(value = "uid", required = false) Long uid, // 允许未登录
            HttpServletRequest request
    ) {
        // 获取 IP (简单获取，实际项目可能需要工具类处理 X-Forwarded-For)
        String ip = request.getRemoteAddr();

        playlistService.incrementPlayCount(id, uid, ip);

        return Result.success("计数成功");
    }


    /**
     * 获取推荐歌单（热度最高）
     *
     * @param limit 获取数量，默认10条
     */
    @GetMapping("/recommend")
    public Result<List<Playlist>> getRecommendPlaylists(@RequestParam(defaultValue = "10") Integer limit) {
        return Result.success(playlistService.getRecommendPlaylists(limit));
    }


    /**
     * 收藏/取消收藏 歌单
     *
     * @param id  歌单ID
     * @param uid 当前登录用户ID (来自拦截器)
     */
    @PostMapping("/collect/{id}")
    public Result<String> collectPlaylist(
            @PathVariable Long id,
            @RequestAttribute("uid") Long uid
    ) {
        return playlistService.collectPlaylist(id, uid);
    }


}