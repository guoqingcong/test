package com.example.demo.controller.client;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.demo.entity.Song;
import com.example.demo.service.SongService;
import com.example.demo.service.UserService;
import com.example.demo.service.dto.RankListVO;
import com.example.demo.utils.Result;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.compress.archivers.ar.ArArchiveEntry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.example.demo.utils.IP.getIpAddress;

@RestController
@RequestMapping("/api/client/song")
public class ClientSongController {

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private UserService userService;
    @Autowired
    private SongService songService;

    /**
     * 歌曲播放上报
     */
    @PostMapping("/{id}/play")
    public Result<String> incrementSongPlayCount(
            @PathVariable Long id,
            @RequestAttribute(value = "uid", required = false) Long uid,
            HttpServletRequest request
    ) {
        // 🔥 使用工具方法获取真实 IP (兼容 Nginx/代理)
        String ip = getIpAddress(request);

//        System.out.println("Controller最终收到的uid: " + uid);


        // 调用 Service
        songService.incrementSongPlayCount(id, uid, ip);

        return Result.success("ok");
    }


    /**
     * 获取歌曲详情页数据
     */
    @GetMapping("/{id}")
    public Result<Map<String, Object>> getSongDetail(@PathVariable Long id) {
        Map<String, Object> data = new HashMap<>();

        // 1. 歌曲详情
        Song song = songService.getById(id);
        // 如果需要，这里可以手动填充 artistName 列表 (如果MyBatis Handler没生效)
        data.put("song", song);

        // 2. 获取评论 (这里简单查前20条，实际应分页)
        // 建议关联 user 表查头像昵称，或使用 VO
        // 这里伪代码演示
        /*
        List<CommentVO> comments = commentService.getCommentsBySongId(id);
        data.put("comments", comments);
        data.put("commentCount", commentService.count(songId));
        */

        // 模拟空数据，防止前端报错
        data.put("comments", new ArrayList<>());
        data.put("commentCount", 0);

        return Result.success(data);
    }

    /**
     * 获取新歌速递
     * @param params 例如：{"语种":"华语"}
     * @return 歌曲列表
     */
    @GetMapping("/new")
    public Result<List<Song>> getNewSongs(
            // 接收 JSON 字符串，例如：{"语种":"华语"}
            @RequestParam(required = false) String params
    ) {
        return Result.success(songService.getNewSongs(params));
    }


    /**
     * 获取排行榜歌曲 (优化后：瘦身并引入缓存)
     */
    @GetMapping("/rank")
    public Result<RankListVO> getRankList(@RequestParam String type) {
        // 调用 Service 获取结果，Controller 不再关心具体 SQL
        RankListVO list = songService.getRankList(type);
        return Result.success(list);
    }
}
