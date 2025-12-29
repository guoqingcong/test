package com.example.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.demo.dao.PlaylistCollectionMapper;
import com.example.demo.dao.PlaylistMapper;
import com.example.demo.dao.PlaylistSongMapper;
import com.example.demo.entity.*;
import com.example.demo.service.PlaylistService;
import com.example.demo.service.SongService;
import com.example.demo.service.UserService;
import com.example.demo.utils.Result;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class PlaylistServiceImpl extends ServiceImpl<PlaylistMapper, Playlist> implements PlaylistService {

    @Autowired
    private PlaylistSongMapper playlistSongMapper; // 需自行创建
    @Autowired
    private SongService songService;
    @Autowired
    private StringRedisTemplate redisTemplate;
    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserService userService;

    // 1. 获取我的歌单列表
    @Override
    public List<Playlist> getMyPlaylists(Long userId) {
        QueryWrapper<Playlist> query = new QueryWrapper<>();
        query.eq("user_id", userId);
        query.orderByDesc("create_time");

        List<Playlist> playlists = this.list(query);

        // 🔥🔥🔥 核心新增：统计歌曲数量 🔥🔥🔥
        if (!playlists.isEmpty()) {
            List<Long> pids = playlists.stream().map(Playlist::getId).collect(Collectors.toList());

            // SELECT playlist_id, COUNT(*) as cnt FROM music_playlist_song WHERE playlist_id IN (...) GROUP BY playlist_id
            QueryWrapper<PlaylistSong> countQuery = new QueryWrapper<>();
            countQuery.select("playlist_id", "count(*) as total");
            countQuery.in("playlist_id", pids);
            countQuery.groupBy("playlist_id");

            List<Map<String, Object>> counts = playlistSongMapper.selectMaps(countQuery);
            Map<Long, Long> countMap = new HashMap<>();

            for (Map<String, Object> map : counts) {
                countMap.put((Long)map.get("playlist_id"), (Long)map.get("total"));
            }

            // 填回去
            for (Playlist p : playlists) {
                // 记得在 Playlist 实体里加 @TableField(exist=false) private Long songCount;
                p.setSongCount(countMap.getOrDefault(p.getId(), 0L));
            }
        }

        return playlists;
    }


    // 2. 创建歌单
    @Override
    public void createPlaylist(String title, Long userId) {
        Playlist playlist = new Playlist();
        playlist.setTitle(title);
        playlist.setUserId(userId);
        playlist.setCover("https://cube.elemecdn.com/e/fd/0fc7d20532fdaf769a25683617711png.png"); // 默认封面
        this.save(playlist);
    }

    // 3. 添加歌曲到歌单
    @Transactional(rollbackFor = Exception.class)
    @Override
    public void addSongToPlaylist(Long playlistId, Long songId, Long userId) {
        // A. 安全检查：歌单是否属于当前用户？
        Playlist playlist = this.getById(playlistId);
        if (playlist == null || !playlist.getUserId().equals(userId)) {
            throw new RuntimeException("无权操作此歌单");
        }

        // B. 查重：是否已存在
        QueryWrapper<PlaylistSong> query = new QueryWrapper<>();
        query.eq("playlist_id", playlistId).eq("song_id", songId);
        if (playlistSongMapper.selectCount(query) > 0) {
            throw new RuntimeException("歌曲已存在于该歌单");
        }

        // C. 插入关联
        PlaylistSong relation = new PlaylistSong();
        relation.setPlaylistId(playlistId);
        relation.setSongId(songId);
        playlistSongMapper.insert(relation);

        // D. (可选) 更新歌单封面为最新歌曲的封面
        Song song = songService.getById(songId);
        if (song != null) {
            playlist.setCover(song.getCover());
            this.updateById(playlist);
        }
    }


    @Override
    public Map<String, Object> getPlaylistDetail(Long playlistId, Long currentUid) {
        // 1. 查歌单本体
        Playlist playlist = this.getById(playlistId);
        if (playlist == null) {
            throw new RuntimeException("歌单不存在");
        }

        String userName = null; // 初始化用户名
        Long userId = playlist.getUserId(); // 获取歌单关联的用户ID
        if (userId != null) { // 先判断 userId 不为空，避免无效查询
            User user = userService.getById(userId);
            if (user != null) { // 判断用户是否存在，避免空指针
                userName = user.getNickname(); // 获取用户名
                // 可选：直接将 userName 存入 Playlist 对象（前端可通过 playlist.userName 获取，更友好）
                playlist.setUserName(userName);
            }
        }

        // 2. 查关联的歌曲 ID 列表 (保持你原有的逻辑)
        List<Object> songIdsObj = playlistSongMapper.selectObjs(
                new QueryWrapper<PlaylistSong>()
                        .select("song_id")
                        .eq("playlist_id", playlistId)
                        .orderByAsc("sort_order")
        );

        List<Song> songs = new ArrayList<>();
        if (songIdsObj != null && !songIdsObj.isEmpty()) {
            List<Long> songIds = songIdsObj.stream()
                    .map(id -> Long.valueOf(id.toString()))
                    .collect(Collectors.toList());
            songs = songService.listByIds(songIds);
        }

        // 3. 🔥 核心修改：判断当前用户是否收藏该歌单
        boolean isCollected = false;
        if (currentUid != null) {
            // 查询收藏表是否存在对应的记录
            Long count = playlistCollectionMapper.selectCount(
                    new QueryWrapper<PlaylistCollection>()
                            .eq("playlist_id", playlistId)
                            .eq("user_id", currentUid)
            );
            isCollected = count > 0;
        }

        // 4. 组装结果
        Map<String, Object> result = new HashMap<>();
        result.put("playlist", playlist);
        result.put("songs", songs);
        result.put("isCollected", isCollected); // 🔥 将收藏状态放入 Map 返回给前端

        return result;
    }

    @Override
    public void updatePlaylistInfo(Playlist playlist, Long userId) {
        // 1. 先查出数据库里的旧数据
        Playlist old = this.getById(playlist.getId());
        if (old == null) {
            throw new RuntimeException("歌单不存在");
        }

        // 2. 安全校验
        if (!old.getUserId().equals(userId)) {
            throw new RuntimeException("您无权修改此歌单");
        }

        // 3. 动态更新字段
        if (StringUtils.hasText(playlist.getTitle())) {
            old.setTitle(playlist.getTitle());
        }
        if (StringUtils.hasText(playlist.getCover())) {
            old.setCover(playlist.getCover());
        }
        if (StringUtils.hasText(playlist.getDescription())) {
            old.setDescription(playlist.getDescription());
        }

        // 🔥🔥🔥🔥🔥 新增：修复标签无法更新的问题 🔥🔥🔥🔥🔥
        // 注意：tags 是 Map 类型，判断它不为 null 且不为空
        if (playlist.getTags() != null && !playlist.getTags().isEmpty()) {
            old.setTags(playlist.getTags());
        }

        // 如果你允许用户“清空”所有标签，还需要特殊处理。
        // 但通常 playlist.getTags() 如果为 null，代表前端没传该字段，不更新。

        // 4. 执行更新
        this.updateById(old);
    }

    @Override
    public void addSongsToPlaylist(Long playlistId, List<Long> songIds, Long userId) {
        // 1. 鉴权：检查歌单是否属于当前用户
        Playlist playlist = this.getById(playlistId);
        if (playlist == null) throw new RuntimeException("歌单不存在");
        if (!playlist.getUserId().equals(userId)) throw new RuntimeException("无权操作此歌单");

        // 2. 查重：一次性查出该歌单里已有的所有歌曲ID
        // SELECT song_id FROM music_playlist_song WHERE playlist_id = ?
        List<Object> existingObjs = playlistSongMapper.selectObjs(
                new QueryWrapper<PlaylistSong>()
                        .select("song_id")
                        .eq("playlist_id", playlistId)
        );

        // 转为 Set 方便比对
        Set<Long> existingIds = existingObjs.stream()
                .map(id -> Long.valueOf(id.toString()))
                .collect(Collectors.toSet());

        // 3. 过滤出需要插入的新ID
        List<Long> toInsertIds = songIds.stream()
                .filter(id -> !existingIds.contains(id)) // 过滤掉已存在的
                .distinct() // 去重
                .collect(Collectors.toList());

        if (toInsertIds.isEmpty()) {
            // 如果所有歌都已经存在了，就不报错，直接返回成功即可，体验更好
            return;
        }

        // 4. 批量插入
        for (Long songId : toInsertIds) {
            PlaylistSong relation = new PlaylistSong();
            relation.setPlaylistId(playlistId);
            relation.setSongId(songId);
            // 简单处理排序：默认放在最后，或者不处理 sort_order
            playlistSongMapper.insert(relation);
        }

        // 5. 更新歌单封面 (取最后加入的一首歌的封面)
        Song lastSong = songService.getById(toInsertIds.get(toInsertIds.size() - 1));
        if (lastSong != null && StringUtils.hasText(lastSong.getCover())) {
            playlist.setCover(lastSong.getCover());
            this.updateById(playlist);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class) // 开启事务，保证原子性
    public void deletePlaylist(Long playlistId, Long userId) {
        // 1. 查出歌单
        Playlist playlist = this.getById(playlistId);
        if (playlist == null) {
            throw new RuntimeException("歌单不存在"); // 或者直接返回
        }

        // 2. 🔥🔥🔥 安全校验：只能删除自己创建的 🔥🔥🔥
        if (!playlist.getUserId().equals(userId)) {
            throw new RuntimeException("您无权删除此歌单");
        }

        // 3. 删除关联表数据 (该歌单下的歌曲记录)
        QueryWrapper<PlaylistSong> deleteRelationWrapper = new QueryWrapper<>();
        deleteRelationWrapper.eq("playlist_id", playlistId);
        playlistSongMapper.delete(deleteRelationWrapper);

        // 4. 删除歌单本体
        this.removeById(playlistId);
    }


    @Override
    public void removeSongFromPlaylist(Long playlistId, Long songId, Long userId) {
        // 1. 鉴权：先查歌单，确保是当前用户的
        Playlist playlist = this.getById(playlistId);
        if (playlist == null) {
            throw new RuntimeException("歌单不存在");
        }
        if (!playlist.getUserId().equals(userId)) {
            throw new RuntimeException("无权操作此歌单");
        }

        // 2. 删除关联表记录
        QueryWrapper<PlaylistSong> query = new QueryWrapper<>();
        query.eq("playlist_id", playlistId)
                .eq("song_id", songId);

        int deleted = playlistSongMapper.delete(query);

        if (deleted == 0) {
            throw new RuntimeException("该歌曲不在歌单中");
        }
    }

    @Override
    public void incrementPlayCount(Long playlistId, Long userId, String ip) {
        // 1. 构造唯一标识 (如果有登录用 userId，没登录用 IP)
        String identity = (userId != null) ? "u_" + userId : "ip_" + ip;
        String cacheKey = "playlist:played:" + playlistId + ":" + identity;

        // 2. 检查 Redis 锁 (防止重复计数)
        // Boolean.TRUE.equals 防止空指针
        if (redisTemplate.hasKey(cacheKey)) {
            return; // 已经记录过了，直接返回
        }

        // 3. 数据库播放量 +1 (使用 MyBatisPlus 的 updateWrapper 实现原子更新)
        UpdateWrapper<Playlist> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", playlistId).setSql("play_count = play_count + 1");
        this.update(updateWrapper);

        // 4. 写入 Redis 标记，设置 24 小时过期 (即同一人每天算一次)
        redisTemplate.opsForValue().set(cacheKey, "1", 24, TimeUnit.HOURS);
    }

//    @Override
//    public Page<Playlist> search(Integer page, Integer size, String paramsJson) {
//        // 1. 准备分页对象
//        Page<Playlist> pageParam = new Page<>(page, size);
//
//        // 2. 准备查询构造器
//        QueryWrapper<Playlist> query = new QueryWrapper<>();
//
//        // 3. 解析参数并构建查询条件
//        if (StringUtils.hasText(paramsJson)) {
//            try {
//                // 将 JSON 字符串转为 Map
//                Map<String, String> searchMap = objectMapper.readValue(paramsJson, new TypeReference<Map<String, String>>() {});
//
//                // 遍历 Map，拼接 SQL
//                searchMap.forEach((category, tag) -> {
//                    if (StringUtils.hasText(tag)) {
//                        // 使用 JSON_CONTAINS 进行精确匹配
//                        // apply 防止 SQL 注入的风险较小，因为 key 是有限的分类，但仍需注意
//                        query.apply("JSON_CONTAINS(tags, {0}, '$.\"' + {1} + '\"')",
//                                "\"" + tag + "\"",  // value: "流行"
//                                category            // key: 风格
//                        );
//                    }
//                });
//            } catch (JsonProcessingException e) {
//                log.error("歌单搜索参数解析失败", e);
//
//                // 解析失败可以选择抛出异常，或者忽略过滤条件直接返回全部
//                // throw new RuntimeException("参数格式错误");
//            }
//        }
//
//        // 4. 添加默认排序
//        query.orderByDesc("create_time");
//
//        // 5. 执行查询并返回
//        return this.page(pageParam, query);
//    }

    @Override
    public Page<Playlist> search(Integer page, Integer size, String paramsJson, String sort) {
        Page<Playlist> pageParam = new Page<>(page, size);
        QueryWrapper<Playlist> query = new QueryWrapper<>();

        if (StringUtils.hasText(paramsJson)) {
            try {
                Map<String, String> searchMap = objectMapper.readValue(paramsJson, new TypeReference<Map<String, String>>() {});

                // 🔥 核心逻辑解释：
                // 假设 searchMap 只有 {"语种": "欧美"}
                // 循环只运行一次，SQL 只有: JSON_CONTAINS(tags, "欧美", "$.语种")
                // 结果：只要语种包含欧美的歌单，无论它是什么风格、什么场景，都会被查出来！
                searchMap.forEach((category, tag) -> {
                    if (StringUtils.hasText(tag)) {
                        // 1. 组装 JSON 格式的值
                        // 目标：让数据库看到 "欧美" (带双引号的字符串)，而不是 欧美 (列名)
                        String jsonValue = "\"" + tag + "\"";

                        // 2. 🔥🔥🔥 核心修复：在 Java 层组装好完整的 Path 字符串 🔥🔥🔥
                        // 目标：生成 $."语种"
                        // 必须给 Key 加上双引号，否则中文 Key (如 $.语种) 在某些 MySQL 版本会报错
                        String jsonPath = "$." + "\"" + category + "\"";

                        // 3. 执行查询
                        // 此时 {0} 是 jsonValue, {1} 是 jsonPath
                        // 生成的 SQL: JSON_CONTAINS(tags, '"欧美"', '$."语种"')
                        query.apply("JSON_CONTAINS(tags, {0}, {1})", jsonValue, jsonPath);
                    }
                });
            } catch (Exception e) {
                log.error("JSON解析失败", e);
            }
        }

        // 🔥🔥🔥 核心修改：根据 sort 参数决定排序方式 🔥🔥🔥
        if ("hot".equals(sort)) {
            // 按播放量倒序（假设数据库字段叫 play_count）
            // 如果你的字段叫 view_count，请修改这里
            query.orderByDesc("play_count");
        } else {
            // 默认：按创建时间倒序（最新）
            query.orderByDesc("create_time");
        }
        return this.page(pageParam, query);
    }


    @Override
    public List<Playlist> getRecommendPlaylists(Integer limit) {
        QueryWrapper<Playlist> query = new QueryWrapper<>();
        // 按播放量倒序排列
        query.orderByDesc("play_count");
        // 限制返回数量
        query.last("LIMIT " + limit);

        return this.list(query);
    }


    @Autowired
    private PlaylistMapper playlistMapper;
    @Autowired
    private PlaylistCollectionMapper playlistCollectionMapper;

    @Transactional
    @Override
    public Result<String> collectPlaylist(Long playlistId, Long uid) {
        // 1. 查询歌单是否存在
        Playlist playlist = playlistMapper.selectById(playlistId);
        if (playlist == null) {
            return Result.error("歌单不存在");
        }

        // 2. 规则校验：不允许收藏自己创建的歌单
        if (playlist.getUserId().equals(uid)) {
            return Result.error("不能收藏自己创建的歌单");
        }

        // 3. 规则校验：只能收藏公共歌单 (假设 1为公共，0为私有)
        // 如果你的数据库里没这个字段，建议加一个 is_public
        if (playlist.getIsPublic() != 1) {
            return Result.error("私有歌单不可收藏");
        }

        // 4. 判断是否已经收藏
        QueryWrapper<PlaylistCollection> qw = new QueryWrapper<>();
        qw.eq("user_id", uid).eq("playlist_id", playlistId);
        PlaylistCollection exist = playlistCollectionMapper.selectOne(qw);

        if (exist != null) {
            // 如果已收藏，则执行“取消收藏”
            playlistCollectionMapper.delete(qw);
            return Result.success("已取消收藏");
        } else {
            // 如果未收藏，则执行“添加收藏”
            PlaylistCollection collection = new PlaylistCollection();
            collection.setUserId(uid);
            collection.setPlaylistId(playlistId);
            playlistCollectionMapper.insert(collection);
            return Result.success("收藏成功");
        }
    }

    @Override
    public List<Playlist> getCollectedPlaylists(Long userId) {
        return playlistMapper.selectCollectedPlaylists(userId);
    }
}