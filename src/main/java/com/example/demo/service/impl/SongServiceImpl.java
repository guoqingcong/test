package com.example.demo.service.impl;

import cn.hutool.core.io.FileUtil;
import com.alibaba.excel.EasyExcel;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.demo.dao.*;
import com.example.demo.entity.*;
import com.example.demo.service.AlbumService;
import com.example.demo.service.ArtistService;
import com.example.demo.service.FileService;
import com.example.demo.service.SongService;
import com.example.demo.service.dto.*;
import com.example.demo.utils.AudioUtil;
import com.example.demo.utils.DropDownWriteHandler;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.zset.Aggregate;
import org.springframework.data.redis.connection.zset.Weights;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.Serializable;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;


@Service
public class SongServiceImpl extends ServiceImpl<SongMapper, Song> implements SongService {

    @Autowired
    private ArtistService artistService; // 注入
    @Autowired
    private AlbumService albumService;

    @Autowired
    private FileService fileService; // 确保注入了 FileService

    @Autowired
    private SongArtistMapper songArtistMapper; // 注入关联表Mapper
    @Autowired
    private ArtistMapper artistMapper;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired private AlbumMapper albumMapper;

    @Autowired
    private AlbumSongMapper albumSongMapper; // 注入中间表 Mapper

    @Autowired
    private ListenLogMapper listenLogMapper; // 🔥 注入此 Mapper 解决“无法解析符号”问题

    @Autowired
    private UserSongStatsMapper userSongStatsMapper;

    @Autowired
    private UserMapper userMapper;


    /**
     * 辅助方法：检查歌曲是否有有效歌手关联
     */
    private void checkSongHasArtist(Long songId, String songTitle) {
        QueryWrapper<SongArtist> query = new QueryWrapper<>();
        query.eq("song_id", songId);
        Long count = songArtistMapper.selectCount(query);

        if (count == 0) {
            throw new RuntimeException("歌曲《" + songTitle + "》暂无关联歌手，禁止上架！请先编辑并关联歌手。");
        }
    }


    /**
     * 修改批量审核逻辑
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchAudit(List<Long> ids, Integer status, String remark) {
        List<Song> songs = ids.stream().map(id -> {
            Song s = new Song();
            s.setId(id);
            s.setStatus(status);
            s.setRemark(remark);
            return s;
        }).collect(Collectors.toList());

        // 🔥🔥🔥 核心新增：如果是“上架/通过”操作，必须检查关联完整性 🔥🔥🔥
        if (status == 1) {
            for (Long id : ids) {
                // 为了报错能显示歌名，这里可能需要查一下，或者只报ID
                Song existSong = this.getById(id);
                if (existSong != null) {
                    checkSongHasArtist(id, existSong.getTitle());
                }
            }
        }

        this.updateBatchById(songs);
    }

//    @Override
//    public Page<Song> querySongs(SongQueryDTO query) {
//        // 1. 处理分页参数，防止空指针
//        long current = query.getPage() == null ? 1 : query.getPage();
//        long size = query.getSize() == null ? 10 : query.getSize();
//
//        Page<Song> page = new Page<>(current, size);
//
//        // 2. 构建查询条件
//        QueryWrapper<Song> wrapper = new QueryWrapper<>();
//        if (StringUtils.hasText(query.getKeyword())) {
//            wrapper.and(w -> w.like("title", query.getKeyword())
//                    .or()
//                    .like("artist_name", query.getKeyword()));
//        }
//        if (query.getStatus() != null) {
//            wrapper.eq("status", query.getStatus());
//        }
//
//        // 3. 排序：最新上传在前
//        wrapper.orderByDesc("create_time");
//
//        // 4. 执行查询
//        return this.page(page, wrapper);
//    }


//    @Override
//    public Page<Song> querySongs(SongQueryDTO query) {
//        // 1. 分页查询 (保持原有逻辑)
//        Page<Song> page = new Page<>(
//                query.getPage() == null ? 1 : query.getPage(),
//                query.getSize() == null ? 10 : query.getSize()
//        );
//
//        QueryWrapper<Song> wrapper = new QueryWrapper<>();
//        if (StringUtils.hasText(query.getKeyword())) {
//            wrapper.and(w -> w.like("title", query.getKeyword())
//                    // MySQL JSON 搜索语法，或者直接利用 LIKE 的隐式转换
//                    // 隐式转换：WHERE artist_name LIKE '%keyword%' 依然有效
//                    .or().like("artist_name", query.getKeyword()));
//        }
//
//        if (StringUtils.hasText(query.getAlbumName())) {
//            wrapper.like("album_name", query.getAlbumName());
//        }
//        if (query.getStatus() != null) {
//            wrapper.eq("status", query.getStatus());
//        }
//        wrapper.orderByDesc("create_time");
//
//        this.page(page, wrapper);
//
//        // 2. 遍历查询结果，填充 artists 详情
//        if (page.getRecords() != null && !page.getRecords().isEmpty()) {
//            for (Song song : page.getRecords()) {
//
//                // 查关联表，获取 List<Object>
//                List<Object> rawIds = songArtistMapper.selectObjs(
//                        new QueryWrapper<SongArtist>()
//                                .select("artist_id")
//                                .eq("song_id", song.getId())
//                );
//
//                if (rawIds != null && !rawIds.isEmpty()) {
//                    // 🔥🔥🔥 核心修复：先转换类型，再查库 🔥🔥🔥
//                    // 将 Object (可能是 Integer) 安全转换为 Long
//                    List<Long> artistIds = rawIds.stream()
//                            .map(obj -> Long.valueOf(obj.toString()))
//                            .collect(Collectors.toList());
//
//                    // 现在传入的是 List<Long>，类型安全
//                    List<Artist> artists = artistMapper.selectBatchIds(artistIds);
//
//                    song.setArtists(artists); // 塞入实体
//                    song.setArtistIds(artistIds); // 塞入ID列表
//                }
//            }
//        }
//
//        return page;
//    }

    @Override
    public Page<Song> querySongs(SongQueryDTO query) {
        // 1. 分页查询主表 (第 1 次查库)
        Page<Song> page = new Page<>(
                query.getPage() == null ? 1 : query.getPage(),
                query.getSize() == null ? 10 : query.getSize()
        );

        QueryWrapper<Song> wrapper = new QueryWrapper<>();
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.and(w -> w.like("title", query.getKeyword())
                    .or()
                    .like("artist_name", query.getKeyword()));
        }
        if (StringUtils.hasText(query.getAlbumName())) {
            wrapper.like("album_name", query.getAlbumName());
        }
        if (query.getStatus() != null) {
            wrapper.eq("status", query.getStatus());
        }
        wrapper.orderByDesc("create_time");

        this.page(page, wrapper);

        // 如果没有数据，直接返回
        List<Song> songs = page.getRecords();
        if (songs == null || songs.isEmpty()) {
            return page;
        }

        // ================================================================
        // 🔥🔥🔥 性能优化核心：批量查询，内存组装 (替代 for 循环查库) 🔥🔥🔥
        // ================================================================

        // 1. 提取当前页所有歌曲的 ID
        List<Long> songIds = songs.stream().map(Song::getId).collect(Collectors.toList());

        // 2. 批量查关联表 (第 2 次查库)
        // SELECT * FROM music_song_artist WHERE song_id IN (1, 2, 3...)
        QueryWrapper<SongArtist> relationQuery = new QueryWrapper<>();
        relationQuery.in("song_id", songIds);
        List<SongArtist> relations = songArtistMapper.selectList(relationQuery);

        if (!relations.isEmpty()) {
            // 3. 提取所有涉及的歌手 ID (去重)
            Set<Long> artistIdsSet = relations.stream()
                    .map(SongArtist::getArtistId)
                    .collect(Collectors.toSet());

            // 4. 批量查歌手详情 (第 3 次查库)
            // SELECT * FROM music_artist WHERE id IN (101, 102...)
            List<Artist> artists = artistMapper.selectBatchIds(artistIdsSet);

            // 转为 Map 方便快速查找: ID -> Artist对象
            Map<Long, Artist> artistMap = artists.stream()
                    .collect(Collectors.toMap(Artist::getId, a -> a));

            // 5. 在内存中进行配对 (双层循环在内存里跑，速度极快，忽略不计)
            for (Song song : songs) {
                // 找到这就歌对应的中间记录
                List<SongArtist> myRelations = relations.stream()
                        .filter(r -> r.getSongId().equals(song.getId()))
                        .collect(Collectors.toList());

                // 找到对应的歌手对象
                List<Artist> myArtists = new ArrayList<>();
                List<Long> myArtistIds = new ArrayList<>();

                for (SongArtist r : myRelations) {
                    Artist a = artistMap.get(r.getArtistId());
                    if (a != null) {
                        myArtists.add(a);
                        myArtistIds.add(a.getId());
                    }
                }

                // 填充数据
                song.setArtists(myArtists);
                song.setArtistIds(myArtistIds);
            }
        }

        return page;
    }


    /**
     * 处理多歌手逻辑：解析字符串 -> 查找/创建歌手 -> 设置Song的JSON字段 -> 返回ID列表
     * @param song 当前正在处理的 Song 实体 (我们会把 List<String> 塞进去)
     * @param artistNameStr 原始字符串 (如 "周杰伦 / 阿信")
     * @return 解析出的歌手 ID 列表 (用于后续插入关联表)
     */
//    private List<Long> handleArtists(Song song, String artistNameStr) {
//        List<Long> artistIds = new ArrayList<>();
//        List<String> nameList = new ArrayList<>(); // 🔥 用于存入数据库的 JSON 数据
//
//        // 1. 空值处理
//        if (!StringUtils.hasText(artistNameStr)) {
//            nameList.add("群星");
//            song.setArtistName(nameList); // 设为默认值
//            return artistIds;
//        }
//
//        // 2. 切割字符串
//        // 建议：Excel 导入时最好约定用 | 分隔，避免 AC/DC 这种名字被 / 切断
//        // 这里做了兼容：把 、 & | 全部替换为 / 然后分割
//        String[] names = artistNameStr
//                .replace("、", "/")
//                .replace("&", "/")
//                .replace("|", "/")
//                .replace(" ","/")
//                .split("/");
//
//        for (String name : names) {
//            name = name.trim();
//            if (name.isEmpty()) continue;
//
//            // 3. 查库：该歌手是否存在？
//            QueryWrapper<Artist> query = new QueryWrapper<>();
//            query.eq("name", name);
//            Artist artist = artistService.getOne(query);
//
//            if (artist == null) {
//                // 不存在 -> 自动创建
//                artist = new Artist();
//                artist.setName(name);
//                artist.setRegion("其他");
//                artist.setDescription("批量导入自动创建");
//                // 建议设置一个默认头像，防止前端图片加载失败
//                artist.setAvatar("https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png");
//                artistService.save(artist);
//            }
//
//            // 4. 收集数据
//            artistIds.add(artist.getId());  // ID 用于 music_song_artist 关联表
//            nameList.add(artist.getName()); // Name 用于 music_song 主表的 JSON 字段
//        }
//
//        // 5. 🔥🔥🔥 关键修改：将 List<String> 存入实体 🔥🔥🔥
//        // MyBatis-Plus 的 JacksonTypeHandler 会自动将其转换为 JSON 数组 ["周杰伦", "阿信"]
//        song.setArtistName(nameList);
//
//        return artistIds;
//    }

    private List<Long> handleArtists(Song song, String artistNameStr) {
        List<Long> artistIds = new ArrayList<>();
        List<String> nameList = new ArrayList<>();

        if (!StringUtils.hasText(artistNameStr)) {
            nameList.add("群星");
            song.setArtistName(nameList);
            song.setArtistId(Collections.emptyList()); // 设为空列表
            return artistIds;
        }

        String[] names = artistNameStr.replace("、", "/").replace("&", "/").replace("|", "/").replace(" ","/").split("/");

        for (String name : names) {
            name = name.trim();
            if (name.isEmpty()) continue;

            QueryWrapper<Artist> query = new QueryWrapper<>();
            query.eq("name", name);
            Artist artist = artistService.getOne(query);

            if (artist == null) {
                artist = new Artist();
                artist.setName(name);
                artist.setAvatar("https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png");
                artistService.save(artist);
            }

            artistIds.add(artist.getId());
            nameList.add(artist.getName());
        }

        // 🔥 核心修改：同时存入 ID 列表和名称列表到冗余字段
        song.setArtistId(artistIds);
        song.setArtistName(nameList);

        return artistIds;
    }

//    @Override
//    @Transactional(rollbackFor = Exception.class)
//    public void importSongs(MultipartFile file) throws IOException {
//        // 读取 Excel
//        List<SongExcelVO> list = EasyExcel.read(file.getInputStream()).head(SongExcelVO.class).sheet().doReadSync();
//
//        for (SongExcelVO vo : list) {
//            if (!StringUtils.hasText(vo.getTitle()) || !StringUtils.hasText(vo.getUrl())) continue;
//
//            Song song = new Song();
//            song.setTitle(vo.getTitle());
//            song.setAlbumName(vo.getAlbumName());
////            song.setArtistName(vo.getArtistName()); // 存原始字符串 "A / B" 用于列表显示
//
//            // 🔥 Excel 逻辑变更：现在 Excel 里填的是 HTTP 链接
//            // 直接存入数据库，不再进行本地文件复制
//            song.setUrl(vo.getUrl());
//            song.setCover(vo.getCover());
//
//            song.setStatus(1); // 默认发布
//
//            List<Long> artistIds = handleArtists(song, vo.getArtistName());
//            // 处理主歌手ID (取第一个歌手作为主ID，兼容旧逻辑)
//            if (!artistIds.isEmpty()) {
//                song.setArtistId(artistIds.get(0));
//            }
//
//            // 保存歌曲
//            this.save(song);
//
//            // 🔥 保存多对多关联
//            for (Long aid : artistIds) {
//                SongArtist relation = new SongArtist();
//                relation.setSongId(song.getId());
//                relation.setArtistId(aid);
//                songArtistMapper.insert(relation);
//            }
//        }
//    }


@Override
@Async // 让这个方法在独立线程跑，不阻塞主线程
//@Transactional(rollbackFor = Exception.class)
public void importSongs(MultipartFile file) throws IOException {
    // 1. 读取Excel文件
    List<SongExcelVO> list = EasyExcel.read(file.getInputStream())
            .head(SongExcelVO.class)
            .sheet()
            .doReadSync();

    // 2. 初始化导入统计
    int successCount = 0;    // 成功数
    int failCount = 0;       // 失败数
    int skipCount = 0;       // 跳过数（基础校验失败）

    // 3. 遍历处理每一条歌曲数据
    for (SongExcelVO vo : list) {
        try {
            // ========== 基础校验 ==========
            if (!StringUtils.hasText(vo.getTitle()) || !StringUtils.hasText(vo.getUrl())) {
                skipCount++;
                System.err.println("⚠️ 跳过：歌名或歌曲路径为空 -> 歌名=" + vo.getTitle());
                continue;
            }

            // ========== 构建歌曲基础信息 ==========
            Song song = new Song();
            song.setTitle(vo.getTitle());
            if (StringUtils.hasText(vo.getAlbumName())) {
                // 按照 "/" 或其他约定的分隔符拆分，并去除空格
                List<String> albumNames = Arrays.stream(vo.getAlbumName().split("/"))
                        .map(String::trim)
                        .filter(StringUtils::hasText)
                        .collect(Collectors.toList());
                song.setAlbumName(albumNames);
            } else {
                // 如果没有值，设为空列表而不是 null，防止数据库报错
                song.setAlbumName(Collections.emptyList());
            }
            song.setStatus(1); // 默认发布状态

            // 文件夹命名规则：歌手为空则"群星"，专辑为空则"single"
            String folderArtist = StringUtils.hasText(vo.getArtistName()) ? vo.getArtistName() : "群星";
            String folderAlbum = StringUtils.hasText(vo.getAlbumName()) ? vo.getAlbumName() : "single";

            // ========== 处理歌曲文件（本地路径转Web URL） ==========
//            String webUrl = fileService.importLocalFile(
//                    vo.getUrl(),
//                    "song",
//                    folderArtist,
//                    folderAlbum,
//                    vo.getTitle() // 歌曲文件用歌名命名："歌名_UUID.wav"
//            );
            // 处理歌曲
            FileUploadResult songResult = fileService.importLocalFile(
                    vo.getUrl(), "song", folderArtist, folderAlbum, vo.getTitle()
            );

            // 歌曲文件处理失败则跳过当前条
            if (songResult == null) {
                failCount++;
                System.err.println("❌ 失败：文件不存在或无法读取 -> 歌名=" + vo.getTitle() + "，路径=" + vo.getUrl());
                continue;
            }
            song.setUrl(songResult.getUrl());
            // 自动填充时长 (无需 Excel 填写)
            song.setDuration(songResult.getDuration());

            // ========== 处理封面文件（动态命名） ==========
            if (StringUtils.hasText(vo.getCover())) {
                // 封面命名逻辑：有专辑名且非single则用专辑名，否则用歌名
                String coverName = StringUtils.hasText(vo.getAlbumName()) && !"single".equalsIgnoreCase(vo.getAlbumName())
                        ? vo.getAlbumName()
                        : vo.getTitle();

                FileUploadResult coverResult = fileService.importLocalFile(
                        vo.getCover(),
                        "cover",
                        folderArtist,
                        folderAlbum,
                        coverName // 封面动态命名
                );
                if (coverResult != null) {
                    song.setCover(coverResult.getUrl());
                } else {
                    System.err.println("⚠️ 警告：封面文件处理失败 -> 歌名=" + vo.getTitle() + "，封面路径=" + vo.getCover());
                }
            }

            // ========== 处理歌词文件（读取内容存入数据库） ==========
            if (StringUtils.hasText(vo.getLyricsPath())) {
                File lrcFile = new File(vo.getLyricsPath());
                if (lrcFile.exists() && lrcFile.isFile()) {
                    try {
                        // 读取歌词内容（UTF-8编码，如需兼容GBK可调整）
                        String lyricsContent = FileUtil.readString(lrcFile, StandardCharsets.UTF_8);
                        song.setLyrics(lyricsContent);
                    } catch (Exception e) {
                        System.err.println("⚠️ 警告：歌词读取失败 -> 歌名=" + vo.getTitle() + "，歌词路径=" + vo.getLyricsPath() + "，异常=" + e.getMessage());
                    }
                } else {
                    System.err.println("⚠️ 警告：歌词文件不存在 -> 歌名=" + vo.getTitle() + "，歌词路径=" + vo.getLyricsPath());
                }
            }

            // ========== 处理歌手关联 ==========
            List<Long> artistIds = handleArtists(song, vo.getArtistName());
            // 设置主歌手ID（兼容旧逻辑）
            if (!artistIds.isEmpty()) {
                song.setArtistId(artistIds);
            }

            // ========== 保存数据（单条保存，失败不影响其他） ==========
            this.save(song); // 保存歌曲主表

            // 保存歌曲-歌手多对多关联
            for (Long aid : artistIds) {
                SongArtist relation = new SongArtist();
                relation.setSongId(song.getId());
                relation.setArtistId(aid);
                songArtistMapper.insert(relation);
            }

            // 单条处理成功
            successCount++;
            System.out.println("✅ 成功：导入歌曲 -> 歌名=" + vo.getTitle() + "，歌手=" + vo.getArtistName());

        } catch (Exception e) {
            // 捕获单条异常，统计失败数并继续处理下一条
            failCount++;
            e.printStackTrace();
            System.err.println("❌ 失败：处理歌曲时发生异常 -> 歌名=" + vo.getTitle() + "，异常=" + e.getMessage());
        }
}
}


    @Override
    public void exportSongs(HttpServletResponse response) throws IOException{
        // 1. 设置响应头
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("歌曲列表报表", "UTF-8").replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

        // 2. 查询所有数据 (注意：生产环境可能数据量大，需分页查询写入，这里简化为一次性)
        List<Song> list = this.list();

        // 3. 转换为 ExcelVO (复用之前的 SongExcelVO，或者新建一个 ExportVO)
        List<SongExcelVO> exportList = list.stream().map(s -> {
            SongExcelVO vo = new SongExcelVO();
            vo.setTitle(s.getTitle());

            // 处理歌手名：List -> String
            if (s.getArtistName() != null) {
                vo.setArtistName(String.join(" / ", s.getArtistName()));
            }

            // 🔥 修复点：处理专辑名 List -> String
            if (s.getAlbumName() != null) {
                vo.setAlbumName(String.join(" / ", s.getAlbumName()));
            } else {
                vo.setAlbumName("单曲");
            }

            vo.setUrl(s.getUrl());
            return vo;
        }).collect(Collectors.toList());

        // 4. 写出
        EasyExcel.write(response.getOutputStream(), SongExcelVO.class)
                .sheet("歌曲列表")
                .doWrite(exportList);
    }


    /**
     * 彻底删除歌曲（包含关联关系）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean removeById(Serializable id) {

        // 1. 删除歌手关联
        songArtistMapper.delete(new QueryWrapper<SongArtist>().eq("song_id", id));
        // 2. 删除专辑关联
        albumSongMapper.delete(new QueryWrapper<AlbumSong>().eq("song_id", id));

        // 3. 再删除主表数据
        return super.removeById(id);
    }

    /**
     * 批量彻底删除
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean removeBatchByIds(Collection<?> list) {
        if (list == null || list.isEmpty()) return false;

        // 1. 删除关联表
        QueryWrapper<SongArtist> query = new QueryWrapper<>();
        query.in("song_id", list);
        songArtistMapper.delete(query);

        // 2. 删除主表
        return super.removeBatchByIds(list);
    }

    /**
     * 辅助方法：维护歌曲-歌手关系
     */
    private void saveSongArtistRelation(Long songId, List<Long> artistIds) {
        // 1. 先清理旧关系 (如果是更新)
        QueryWrapper<SongArtist> deleteQuery = new QueryWrapper<>();
        deleteQuery.eq("song_id", songId);
        songArtistMapper.delete(deleteQuery);

        // 2. 建立新关系
        if (artistIds != null && !artistIds.isEmpty()) {
            for (Long artistId : artistIds) {
                songArtistMapper.insert(new SongArtist(songId, artistId));
            }
        }

        // 3. (可选) 如果前端没传拼接好的名字，后端也可以根据 IDs 查名字拼接
        // 这里假设前端已经把 "周杰伦 / 阿信" 拼好传给了 song.artistName
    }

    // 你需要自定义一个新的保存方法，或者在 Controller 调用完 save 后手动调用这个逻辑
    // 建议重写 save 和 updateById 比较麻烦，不如直接在 Controller 或 Service 新增方法

    // 在 Service 接口添加：void saveSongWithArtists(Song song);

//    @Override
//    @Transactional(rollbackFor = Exception.class) // 🔥 开启事务，保证数据一致性
//    public void saveSongWithArtists(Song song) {
//        // 1. 处理歌手名字 (冗余字段)
//        List<Long> artistIds = song.getArtistIds();
//        if (artistIds != null && !artistIds.isEmpty()) {
//            // 根据 ID 查出所有歌手的名字，组成 List<String>
//            List<Artist> artists = artistMapper.selectBatchIds(artistIds);
//            List<String> names = artists.stream()
//                    .map(Artist::getName)
//                    .collect(Collectors.toList());
//
//            // 赋值给 song (MyBatis-Plus 会自动转为 JSON 存入数据库)
//            song.setArtistName(names);
//        } else {
//            // 如果没选歌手，存一个空列表或默认值
//             song.setArtistName(Collections.singletonList("未知歌手"));
//        }
//
//        // 2. 保存/更新主表
//        this.saveOrUpdate(song);
//
//        // 处理关联表
//        // 2. 处理多歌手关联
//        saveSongArtistRelation(song.getId(), song.getArtistIds());
//    }

//    @Override
//    @Transactional(rollbackFor = Exception.class)
//    public void saveSongWithArtists(Song song) {
//        // 如果是直接保存并发布 (status=1)
//        if (song.getStatus() != null && song.getStatus() == 1) {
//            // 如果是新增，检查 artistIds 参数
//            if (song.getId() == null) {
//                if (song.getArtistIds() == null || song.getArtistIds().isEmpty()) {
//                    throw new RuntimeException("发布歌曲必须关联至少一位歌手");
//                }
//            } else {
//                // 如果是更新，且没传 artistIds (单纯改状态)，则检查数据库
//                if (song.getArtistIds() == null) {
//                    checkSongHasArtist(song.getId(), song.getTitle());
//                }
//            }
//        }
//
//        //保存逻辑
//        super.saveOrUpdate(song);
//        // 关联表处理
//        saveSongArtistRelation(song.getId(), song.getArtistIds());
//    }


//    @Override
//    @Transactional(rollbackFor = Exception.class)
//    public void saveSongWithArtists(Song song) {
//        // 1. 保存或更新主表 (status, title 等)
//        this.saveOrUpdate(song);
//
//        // 只有当 artistIds 不为 null 时，才去更新关联表
//        // 如果前端没传 artistIds (为 null)，说明只想更新歌曲基础信息，不动歌手关联
//        // 如果前端传了空数组 []，说明想清空歌手 (如果有这个业务场景的话)
//        if (song.getArtistIds() != null) {
//
//            // 2.1 先删除旧的关联关系
//            QueryWrapper<SongArtist> deleteQuery = new QueryWrapper<>();
//            deleteQuery.eq("song_id", song.getId());
//            songArtistMapper.delete(deleteQuery);
//
//            // 2.2 插入新的关联关系
//            List<Long> artistIds = song.getArtistIds();
//            if (!artistIds.isEmpty()) {
//                for (Long artistId : artistIds) {
//                    SongArtist relation = new SongArtist(song.getId(), artistId);
//                    songArtistMapper.insert(relation);
//                }
//            }
//
//            // 2.3 同步更新主表的冗余字段 (可选，保持数据一致性)
//            // 如果传了ID没传名字，这里最好重新查一下名字填进去，防止冗余字段失效
//            // (代码略，视你是否依赖 artist_name JSON字段而定)
//        }
//    }


//    @Override
//    @Transactional(rollbackFor = Exception.class)
//    public void saveSongWithArtists(Song song) {
//
//        // 🔥🔥🔥 核心新增：同步更新冗余字段 (在保存主表之前做) 🔥🔥🔥
//        // 如果前端传了 artistIds (不为 null)，说明要更新歌手
//        if (song.getArtistIds() != null) {
//            List<Long> newArtistIds = song.getArtistIds();
//
//            if (!newArtistIds.isEmpty()) {
//                // 1. 根据 ID 查出所有歌手的详细信息
//                List<Artist> artists = artistMapper.selectBatchIds(newArtistIds);
//
//                // 2. 提取名字，组成 List<String>
//                List<String> artistNames = artists.stream()
//                        .map(Artist::getName)
//                        .collect(Collectors.toList());
//
//                // 3. 赋值给 Song 实体 (MyBatis-Plus 会自动转为 JSON 存入数据库)
//                song.setArtistName(artistNames);
//            } else {
//                // 如果 ID 列表为空，说明清空了歌手
//                song.setArtistName(Collections.emptyList());
//            }
//        }
//
//        // =========================================================
//
//        // 1. 保存或更新主表 (music_song)
//        // 此时 song.artistName 已经是最新数据了，直接保存即可，不用二次更新
//        this.saveOrUpdate(song);
//
//        // 2. 处理关联表 (music_song_artist)
//        // 如果 artistIds 为 null，说明只改歌名/状态，不动关联，跳过
//        if (song.getArtistIds() != null) {
//
//            // 2.1 先删除旧的关联关系
//            QueryWrapper<SongArtist> deleteQuery = new QueryWrapper<>();
//            deleteQuery.eq("song_id", song.getId());
//            songArtistMapper.delete(deleteQuery);
//
//            // 2.2 插入新的关联关系
//            List<Long> artistIds = song.getArtistIds();
//            if (!artistIds.isEmpty()) {
//                for (Long artistId : artistIds) {
//                    SongArtist relation = new SongArtist(song.getId(), artistId);
//                    songArtistMapper.insert(relation);
//                }
//            }
//        }
//    }


    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveSongWithArtists(Song song) {
        // 如果前端传了 artistIds，说明需要更新歌手信息
        if (song.getArtistIds() != null) {
            List<Long> ids = song.getArtistIds();

            // 🔥 同步更新冗余字段：artistId (List<Long>)
            song.setArtistId(ids);

            if (!ids.isEmpty()) {
                List<Artist> artists = artistMapper.selectBatchIds(ids);
                List<String> names = artists.stream().map(Artist::getName).collect(Collectors.toList());
                // 🔥 同步更新冗余字段：artistName (List<String>)
                song.setArtistName(names);
            } else {
                song.setArtistName(Collections.emptyList());
            }
        }

        // 2. 🔥 处理多专辑冗余字段 (逻辑修正)
        if (song.getAlbumId() != null && !song.getAlbumId().isEmpty()) {
            List<Album> albums = albumMapper.selectBatchIds(song.getAlbumId());
            // 同步 JSON 冗余名称
            song.setAlbumName(albums.stream().map(Album::getName).collect(Collectors.toList()));
        } else {
            song.setAlbumId(Collections.emptyList());
            song.setAlbumName(Collections.emptyList());
        }

        // 1. 保存主表
        this.saveOrUpdate(song);

        // 2. 维护中间表 (music_song_artist)
        if (song.getArtistIds() != null) {
            songArtistMapper.delete(new QueryWrapper<SongArtist>().eq("song_id", song.getId()));
            for (Long aid : song.getArtistIds()) {
                songArtistMapper.insert(new SongArtist(song.getId(), aid));
            }
        }

        // 维护【歌曲-专辑】中间表 (music_album_song)
        if (song.getAlbumIds() != null) { // 假设前端传回 albumIds 数组
            // 先删除旧关联
            albumSongMapper.delete(new QueryWrapper<AlbumSong>().eq("song_id", song.getId()));
            // 插入新关联
            for (Long albumId : song.getAlbumIds()) {
                albumSongMapper.insert(new AlbumSong(albumId, song.getId()));
            }
        }
    }

    @Override
    public void downloadTemplate(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("歌曲导入模板", "UTF-8").replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

        // 1. 定义下拉选项 (对应 SongExcelVO 的列索引，从0开始)
        Map<Integer, String[]> dropDownData = new HashMap<>();
        dropDownData.put(6, new String[]{"华语", "欧美", "日语", "韩语", "粤语"});
        dropDownData.put(7, new String[]{"流行", "摇滚", "民谣", "电子", "舞曲", "说唱", "轻音乐", "爵士", "乡村", "R&B/Soul", "古典", "民族", "英伦", "金属", "朋克", "蓝调", "雷鬼", "世界音乐", "拉丁", "New Age", "古风", "后摇", "Bossa Nova"});
        dropDownData.put(8, new String[]{"清晨", "夜晚", "学习", "工作", "午休", "下午茶", "地铁", "驾车", "运动", "旅行", "散步", "酒吧"});
        dropDownData.put(9, new String[]{"怀旧", "清新", "浪漫", "伤感", "治愈", "放松", "孤独", "感动", "兴奋", "快乐", "安静", "思念"});
        dropDownData.put(10, new String[]{"综艺", "影视原声", "ACG", "儿童", "校园", "游戏", "70后", "80后", "90后", "网络歌曲", "KTV", "经典", "翻唱", "吉他", "钢琴", "器乐", "榜单", "00后"});

        // 2. 创建示例数据
        SongExcelVO example = new SongExcelVO();
        example.setTitle("示例：晴天");
        example.setArtistName("周杰伦");
        example.setAlbumName("叶惠美");
        example.setLanguage("华语"); // 示例中填入默认值
        example.setStyle("流行");

        // 3. 写入流并注册拦截器
        EasyExcel.write(response.getOutputStream(), SongExcelVO.class)
                .registerWriteHandler(new DropDownWriteHandler(dropDownData)) // 注册下拉处理器
                .sheet("歌曲导入模板")
                .doWrite(Collections.singletonList(example));
    }

    @Override
    @Async // 异步执行，避免阻塞请求线程
    public void importSongsAsync(File tempFile, String taskId) {
        // 定义Redis Key（有效期1小时）
        String progressKey = "task:progress:" + taskId;
        String errorKey = "task:error:" + taskId;
        String resultKey = "task:result:" + taskId; // 新增结果统计Key

        try {
            // 1. 读取Excel文件
            List<SongExcelVO> list = EasyExcel.read(tempFile)
                    .head(SongExcelVO.class)
                    .sheet()
                    .doReadSync();

            int total = list.size();
            int current = 0;
            int successCount = 0;    // 成功数
            int failCount = 0;       // 失败数
            int skipCount = 0;       // 跳过数（基础校验失败）

            // 2. 初始化Redis进度（0%）
            redisTemplate.opsForValue().set(progressKey, "0", 1, TimeUnit.HOURS);
            // 清空历史错误信息
            redisTemplate.delete(errorKey);

            // 3. 遍历处理每一条歌曲数据
            for (SongExcelVO vo : list) {
                current++;
                try {
                    // ========== 基础校验 ==========
                    if (!StringUtils.hasText(vo.getTitle()) || !StringUtils.hasText(vo.getUrl())) {
                        skipCount++;
                        System.err.println("⚠️ 任务[" + taskId + "] 跳过：歌名或歌曲路径为空 -> 歌名=" + vo.getTitle());
                        continue;
                    }

                    // ========== 构建歌曲基础信息 ==========
                    Song song = new Song();
                    song.setTitle(vo.getTitle());
                    song.setStatus(1); // 默认发布状态

                    // ========== 处理标签信息 (严格对应 JSON 格式) ==========
// 1. 初始化完整结构的 Map，确保所有 Key 都存在
                    Map<String, List<String>> tagsMap = new LinkedHashMap<>();
                    tagsMap.put("语种", new ArrayList<>());
                    tagsMap.put("风格", new ArrayList<>());
                    tagsMap.put("场景", new ArrayList<>());
                    tagsMap.put("情感", new ArrayList<>());
                    tagsMap.put("主题", new ArrayList<>());

// 2. 填充数据 (根据 Excel 内容，每个分类只取一个值)
                    if (StringUtils.hasText(vo.getLanguage())) {
                        tagsMap.get("语种").add(vo.getLanguage().trim());
                    }
                    if (StringUtils.hasText(vo.getStyle())) {
                        tagsMap.get("风格").add(vo.getStyle().trim());
                    }
                    if (StringUtils.hasText(vo.getScene())) {
                        tagsMap.get("场景").add(vo.getScene().trim());
                    }
                    if (StringUtils.hasText(vo.getEmotion())) {
                        tagsMap.get("情感").add(vo.getEmotion().trim());
                    }
                    if (StringUtils.hasText(vo.getTheme())) {
                        tagsMap.get("主题").add(vo.getTheme().trim());
                    }

// 3. 赋值给实体
                    song.setTags(tagsMap);



                    // 文件夹命名规则：歌手为空则"群星"，专辑为空则"single"
                    String folderArtist = StringUtils.hasText(vo.getArtistName()) ? vo.getArtistName() : "群星";
                    String folderAlbum = StringUtils.hasText(vo.getAlbumName()) ? vo.getAlbumName() : "single";

                    // 自动读取时长 (新增)
                    // 在循环内部
                    String filePath = vo.getUrl();
                    if (StringUtils.hasText(filePath)) {
                        File localFile = new File(filePath);
                        if (localFile.exists()) {
                            // 使用新的 JAVE2 工具类读取
                            Integer duration = AudioUtil.getDuration(localFile);
                            song.setDuration(duration);
                            System.out.println("⏱️ 自动读取时长成功：" + duration + "秒 -> " + vo.getTitle());
                        } else {
                            System.err.println("⚠️ 文件不存在，无法读取时长: " + filePath);
                        }
                    }

                    // ========== 处理歌曲文件（本地路径转Web URL） ==========
                    FileUploadResult songResult = fileService.importLocalFile(
                            vo.getUrl(),
                            "song",
                            folderArtist,
                            folderAlbum,
                            vo.getTitle() // 歌曲文件用歌名命名："歌名_UUID.wav"
                    );

                    // 歌曲文件处理失败则标记为失败
                    if (songResult == null) {
                        failCount++;
                        String errorMsg = "❌ 任务[" + taskId + "] 失败：文件不存在或无法读取 -> 歌名=" + vo.getTitle() + "，路径=" + vo.getUrl();
                        System.err.println(errorMsg);
                        // 追加错误信息到Redis（可选）
                        redisTemplate.opsForList().rightPush(errorKey, errorMsg);
                        continue;
                    }
                    song.setUrl(songResult.getUrl());
//                    song.setDuration(songResult.getDuration());

                    // ========== 处理封面文件（动态命名） ==========
                    if (StringUtils.hasText(vo.getCover())) {
                        // 封面命名逻辑：有专辑名且非single则用专辑名，否则用歌名
                        String coverName = StringUtils.hasText(vo.getAlbumName()) && !"single".equalsIgnoreCase(vo.getAlbumName())
                                ? vo.getAlbumName()
                                : vo.getTitle();

                        FileUploadResult coverResult = fileService.importLocalFile(
                                vo.getCover(),
                                "cover",
                                folderArtist,
                                folderAlbum,
                                coverName // 封面动态命名
                        );
                        if (coverResult != null) {
                            song.setCover(coverResult.getUrl());
                        } else {
                            System.err.println("⚠️ 任务[" + taskId + "] 警告：封面文件处理失败 -> 歌名=" + vo.getTitle() + "，封面路径=" + vo.getCover());
                        }
                    }

                    // ========== 处理歌词文件（读取内容存入数据库） ==========
                    if (StringUtils.hasText(vo.getLyricsPath())) {
                        File lrcFile = new File(vo.getLyricsPath());
                        if (lrcFile.exists() && lrcFile.isFile()) {
                            try {
                                // 读取歌词内容（UTF-8编码，如需兼容GBK可调整）
                                String lyricsContent = FileUtil.readString(lrcFile, StandardCharsets.UTF_8);
                                song.setLyrics(lyricsContent);
                            } catch (Exception e) {
                                String warnMsg = "⚠️ 任务[" + taskId + "] 警告：歌词读取失败 -> 歌名=" + vo.getTitle() + "，歌词路径=" + vo.getLyricsPath() + "，异常=" + e.getMessage();
                                System.err.println(warnMsg);
                                redisTemplate.opsForList().rightPush(errorKey, warnMsg);
                            }
                        } else {
                            String warnMsg = "⚠️ 任务[" + taskId + "] 警告：歌词文件不存在 -> 歌名=" + vo.getTitle() + "，歌词路径=" + vo.getLyricsPath();
                            System.err.println(warnMsg);
                            redisTemplate.opsForList().rightPush(errorKey, warnMsg);
                        }
                    }

                    // ========== 处理歌手关联 ==========
                    List<Long> artistIds = handleArtists(song, vo.getArtistName());

                    // ========== 处理专辑关联 (新增) ==========
                    List<Long> albumIds = handleAlbums(song, vo.getAlbumName());


                    // ========== 保存数据（单条保存，失败不影响其他） ==========
                    this.save(song); // 保存歌曲主表

                    // 保存歌曲-歌手多对多关联
                    for (Long aid : artistIds) {
                        SongArtist relation = new SongArtist();
                        relation.setSongId(song.getId());
                        relation.setArtistId(aid);
                        songArtistMapper.insert(relation);
                    }

                    if (!albumIds.isEmpty()) {
                        for (Long aid : albumIds) {
                            albumSongMapper.insert(new AlbumSong(aid, song.getId()));
                        }
                    }

                    // 单条处理成功
                    successCount++;
                    System.out.println("✅ 任务[" + taskId + "] 成功：导入歌曲 -> 歌名=" + vo.getTitle() + "，歌手=" + vo.getArtistName()+"，专辑="+vo.getAlbumName());

                } catch (Exception e) {
                    // 捕获单条异常，统计失败数并继续处理下一条
                    failCount++;
                    String errorMsg = "❌ 任务[" + taskId + "] 失败：处理歌曲时发生异常 -> 歌名=" + vo.getTitle() + "，异常=" + e.getMessage();
                    System.err.println(errorMsg);
                    e.printStackTrace();
                    // 记录单条错误信息到Redis
                    redisTemplate.opsForList().rightPush(errorKey, errorMsg);
                }

                // ========== 更新Redis进度 ==========
                int percent = (int) ((double) current / total * 100);
                if (percent > 99) percent = 99; // 避免提前显示100%
                redisTemplate.opsForValue().set(progressKey, String.valueOf(percent), 1, TimeUnit.HOURS);
            }

            // ========== 导入完成：更新最终状态 ==========
            redisTemplate.opsForValue().set(progressKey, "100", 1, TimeUnit.HOURS);
            // 保存导入结果统计
            String resultMsg = String.format("总条数：%d，成功：%d，失败：%d，跳过：%d", total, successCount, failCount, skipCount);
            redisTemplate.opsForValue().set(resultKey, resultMsg, 1, TimeUnit.HOURS);

            System.out.println("✅ 任务[" + taskId + "] 导入完成：" + resultMsg);

        } catch (Exception e) {
            // 全局异常处理（Excel读取失败等严重异常）
            e.printStackTrace();
            String errorMsg = "❌ 任务[" + taskId + "] 全局异常：" + e.getMessage();
            // 标记进度为-1，表示导入异常终止
            redisTemplate.opsForValue().set(progressKey, "-1", 1, TimeUnit.HOURS);
            // 保存全局错误信息
            redisTemplate.opsForValue().set(errorKey, errorMsg, 1, TimeUnit.HOURS);
            System.err.println(errorMsg);
        } finally {
            // 无论成功失败，删除临时文件
            if (tempFile.exists()) {
                FileUtil.del(tempFile);
                System.out.println("🗑️ 任务[" + taskId + "] 临时文件已删除：" + tempFile.getAbsolutePath());
            }
        }
    }

    /**
     * 处理专辑逻辑：查找或创建专辑
     * @param albumNameStr Excel或表单传来的专辑名
     * @param artistIds 关联的歌手ID列表（用于新创建专辑时关联歌手）
     * @return 专辑ID
     */
//    private List<Long> handleAlbums(String albumNameStr, List<Long> artistIds) {
//        if (!StringUtils.hasText(albumNameStr)) return Collections.emptyList();
//
//        List<Long> albumIds = new ArrayList<>();
//        // 按 / 分割多个专辑名
//        String[] names = albumNameStr.split("/");
//
//        for (String name : names) {
//            name = name.trim();
//            if (name.isEmpty()) continue;
//
//            QueryWrapper<Album> query = new QueryWrapper<>();
//            query.eq("name", name);
//            Album album = albumMapper.selectOne(query);
//
//            if (album == null) {
//                album = new Album();
//                album.setName(name);
//                album.setCover("https://your-default-album-cover.png");
//                album.setArtistId(artistIds); // 新专辑关联歌手
//                albumMapper.insert(album);
//            }
//            albumIds.add(album.getId());
//        }
//        return albumIds;
//    }


    /**
     * 处理专辑名称，对齐handleArtists逻辑
     * @param song 歌曲对象（用于绑定albumId/albumName）
     * @param albumNameStr Excel中的专辑名称字符串（支持/、|、&、空格等分隔符）
     * @return 专辑ID列表
     */
    private List<Long> handleAlbums(Song song, String albumNameStr) {
        List<Long> albumIds = new ArrayList<>();
        List<String> nameList = new ArrayList<>();

        // 1. 空值处理：专辑名称为空则设为"single"，ID设为空列表
        if (!StringUtils.hasText(albumNameStr)) {
            nameList.add("single");
            song.setAlbumName(nameList); // 绑定专辑名称列表到Song
            song.setAlbumId(Collections.emptyList()); // 绑定专辑ID列表到Song
            return albumIds;
        }

        // 2. 拆分专辑名称（兼容多种分隔符，与歌手逻辑一致）
        String[] names = albumNameStr.replace("、", "/").replace("&", "/").replace("|", "/").replace(" ","/").split("/");

        // 3. 遍历处理每个专辑名称
        for (String name : names) {
            name = name.trim();
            if (name.isEmpty()) continue; // 跳过空字符串

            // 4. 查询专辑是否已存在
            QueryWrapper<Album> query = new QueryWrapper<>();
            query.eq("name", name);
            Album album = albumService.getOne(query); // 需确保注入了albumService

            // 5. 不存在则创建新专辑
            if (album == null) {
                album = new Album();
                album.setName(name); // 设置专辑名称
                // 可选：设置专辑默认封面（对齐歌手的默认头像逻辑）
                album.setCover("https://cube.elemecdn.com/6/94/4d3ea53c084bad6931a56d5158a488jpeg.jpeg");
                // 可选：绑定专辑关联的歌手（若有需求）
                // if (!artistIds.isEmpty()) {
                //     album.setArtistId(artistIds.get(0)); // 设为主歌手
                // }
                albumService.save(album); // 🔥 关键：新专辑存入album主表
            }

            // 6. 收集专辑ID和名称
            albumIds.add(album.getId());
            nameList.add(album.getName());
        }

        // 7. 核心：绑定专辑ID列表和名称列表到Song对象（对齐歌手逻辑）
        song.setAlbumId(albumIds);
        song.setAlbumName(nameList);

        return albumIds;
    }


























































    @Override
    public List<Song> getNewSongs(String paramsJson) {
        QueryWrapper<Song> query = new QueryWrapper<>();

        // 1. 解析 JSON 参数并拼接 SQL
        if (StringUtils.hasText(paramsJson)) {
            try {
                // 将 {"语种":"华语"} 转为 Map
                Map<String, String> searchMap = objectMapper.readValue(paramsJson, new TypeReference<Map<String, String>>() {});

                searchMap.forEach((category, tag) -> {
                    if (StringUtils.hasText(tag) && !"全部".equals(tag)) {
                        // 拼接 SQL: JSON_CONTAINS(tags, '"华语"', '$."语种"')
                        String jsonValue = "\"" + tag + "\"";
                        String jsonPath = "$." + "\"" + category + "\"";
                        query.apply("JSON_CONTAINS(tags, {0}, {1})", jsonValue, jsonPath);
                    }
                });
            } catch (Exception e) {
                log.error("新歌速递参数解析失败", e);
            }
        }

        // 2. 按时间倒序
        query.orderByDesc("create_time");

        // 3. 限制返回数量 (例如最新 50 首)
        query.last("LIMIT 50");

        return this.list(query);
    }



    // --- Redis Key 定义 ---
    private static final String RANK_NEW_CACHE = "music:rank:new"; // 新歌榜 JSON 缓存
    private static final String RANK_TOTAL_ZSET = "song:total_play_rank"; // 总排行榜 (热歌榜)
    private static final String RANK_RISE_PREFIX = "song:rise_rank:"; // 飙升榜前缀 (按天)
    private static final String PLAY_LOCK_PREFIX = "song:played_lock:"; // 防刷锁

    /**
     * 排行榜入口方法
     */
//    @Override
//    public List<Song> getRankList(String type) {
//        try {
//            // 尝试走 Redis 逻辑
//            if ("new".equals(type)) return getNewSongsWithCache();
//            if ("hot".equals(type)) return getSongsFromZSet(RANK_TOTAL_ZSET);
//            if ("rise".equals(type)) return getAdvancedRiseRank();
//        } catch (Exception e) {
//            log.error("Redis 异常，排行榜自动切换至数据库模式:", e);
//        }
//
//        // Redis 故障或捕获到异常后的统一回退逻辑
//        return getFallbackRankFromDb(type);
//    }

    /**
     * 获取排行榜（含总播放量），Redis 优先，异常降级到数据库
     * @param type 榜单类型：new-新歌榜、hot-热歌榜、rise-飙升榜
     * @return 包含歌曲列表 + 总播放量的 VO
     */
    @Override
    public RankListVO getRankList(String type) {
        RankListVO vo = new RankListVO();
        List<Song> songs = null;
        String zsetKey = null;

        try {
            // 1. 优先走 Redis 逻辑
            switch (type) {
                case "new":
                    songs = getNewSongsWithCache();
                    // 新歌榜：计算列表内歌曲的 play_count 总和
                    vo.setTotalPlayCount(calculateNewSongTotalPlay(songs));
                    break;
                case "hot":
                    zsetKey = RANK_TOTAL_ZSET;
                    songs = getSongsFromZSet(zsetKey);
                    // 热歌榜：从 Redis ZSet 直接求和所有成员的分数（总播放量）
                    vo.setTotalPlayCount(calculateZSetTotalScore(zsetKey));
                    break;
                case "rise":
                    songs = getAdvancedRiseRank();
                    vo.setSongs(songs);

                    // 计算这 100 首歌今日的总增量之和，而不是差值之和
                    long totalToday = songs.stream()
                            .mapToLong(s -> s.getPlayCount() == null ? 0 : s.getPlayCount())
                            .sum();
                    vo.setTotalPlayCount(totalToday);
                    break;
                default:
                    log.warn("未知的排行榜类型"+type);
                    // 未知类型直接降级到数据库
                    songs = getFallbackRankFromDb(type);
                    vo.setTotalPlayCount(calculateNewSongTotalPlay(songs));
            }
        } catch (Exception e) {
            log.error("Redis 异常，排行榜自动切换至数据库模式");
            // 2. Redis 异常：统一降级到数据库查询
            songs = getFallbackRankFromDb(type);
            // 数据库模式下，总播放量只能从歌曲列表计算
            vo.setTotalPlayCount(calculateNewSongTotalPlay(songs));
        }

        // 兜底：若歌曲列表为空（Redis/数据库都无数据）
        if (CollectionUtils.isEmpty(songs)) {
            log.warn("排行榜无数据返回空列表");
            songs = List.of();
        }
        vo.setSongs(songs);
        return vo;
    }


    /**
     * 计算新歌榜总播放量（从歌曲列表的 playCount 字段求和）
     */
    private long calculateNewSongTotalPlay(List<Song> songs) {
        if (CollectionUtils.isEmpty(songs)) {
            return 0L;
        }
        return songs.stream()
                .mapToLong(s -> s.getPlayCount() == null ? 0 : s.getPlayCount())
                .sum();
    }

    /**
     * 计算 Redis ZSet 的总分数（热歌榜/飙升榜总播放量）
     */
    private long calculateZSetTotalScore(String zsetKey) {
        if (zsetKey == null || !redisTemplate.hasKey(zsetKey)) {
            return 0L;
        }
        // 取 ZSet 前100名的分数求和（和榜单展示范围一致）
        Set<ZSetOperations.TypedTuple<String>> range = redisTemplate.opsForZSet().reverseRangeWithScores(zsetKey, 0, 99);
        if (CollectionUtils.isEmpty(range)) {
            return 0L;
        }
        return (long) range.stream()
                .mapToDouble(tuple -> tuple.getScore() == null ? 0 : tuple.getScore())
                .sum();
    }


    /**
     * 纯数据库降级查询逻辑
     */
    private List<Song> getFallbackRankFromDb(String type) {
        QueryWrapper<Song> query = new QueryWrapper<>();
        query.eq("status", 1);

        if ("new".equals(type)) {
            query.orderByDesc("create_time");
        } else {
            // 无论热歌还是飙升，在 DB 模式下均降级为按总播放量排序
            query.orderByDesc("play_count");
        }

        query.last("LIMIT 100");
        return this.list(query);
    }

    /**
     * 1. 新歌榜逻辑：基于数据库查询结果的 JSON 整体缓存
     */
    private List<Song> getNewSongsWithCache() {
        String json = redisTemplate.opsForValue().get(RANK_NEW_CACHE);
        if (StringUtils.hasText(json)) {
            return JSON.parseArray(json, Song.class);
        }

        // 缓存失效则查库：按创建时间排序，取前 100
        QueryWrapper<Song> query = new QueryWrapper<>();
        query.eq("status", 1).orderByDesc("create_time").last("LIMIT 100");
        List<Song> list = this.list(query);

        if (!list.isEmpty()) {
            redisTemplate.opsForValue().set(RANK_NEW_CACHE, JSON.toJSONString(list), 1, TimeUnit.HOURS);
        }
        return list;
    }

    /**
     * 2. 飙升榜逻辑：获取今日增量排行，支持凌晨空数据回退
     */
//    private List<Song> getRiseRank() {
//        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
//        String riseKey = RANK_RISE_PREFIX + today;
//
//        Set<String> idsStr = redisTemplate.opsForZSet().reverseRange(riseKey, 0, 99);
//
//        // 如果今日暂无数据，回退到昨天
//        if (CollectionUtils.isEmpty(idsStr)) {
//            String yesterday = LocalDate.now().minusDays(1).format(DateTimeFormatter.ofPattern("yyyyMMdd"));
//            idsStr = redisTemplate.opsForZSet().reverseRange(RANK_RISE_PREFIX + yesterday, 0, 99);
//        }
//
//        // 如果还是没数据，回退到热歌榜
//        if (CollectionUtils.isEmpty(idsStr)) {
//            return getSongsFromZSet(RANK_TOTAL_ZSET);
//        }
//
//        return getOrderedSongsByIds(idsStr);
//    }


//    private List<Song> getAdvancedRiseRank() {
//        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
//        String yesterday = LocalDate.now().minusDays(1).format(DateTimeFormatter.ofPattern("yyyyMMdd"));
//
//        String todayKey = RANK_RISE_PREFIX + today;
//        String yesterdayKey = RANK_RISE_PREFIX + yesterday;
//        String diffKey = "song:rise_diff:" + today; // 结果存储 Key
//
//        try {
//            // 使用 ZUNIONSTORE 计算差值
//            // weights: 1.0 代表今日系数，-1.0 代表昨日系数。结果 = (今日分 * 1.0) + (昨日分 * -1.0)
//            redisTemplate.opsForZSet().unionAndStore(todayKey, Collections.singleton(yesterdayKey), diffKey,
//                    Aggregate.SUM, Weights.of(1.0, -1.0));
//
//            // 设置结果过期时间（1小时即可，频繁更新）
//            redisTemplate.expire(diffKey, 1, TimeUnit.HOURS);
//
//            // 获取增量最大的前 100 名
//            Set<String> idsStr = redisTemplate.opsForZSet().reverseRange(diffKey, 0, 99);
//            return getOrderedSongsByIds(idsStr);
//        } catch (Exception e) {
//            log.error("Redis计算飙升榜失败，触发降级", e);
//            return getFallbackRankFromDb("rise"); // 触发下方提到的 DB 降级
//        }
//    }

    private List<Song> getAdvancedRiseRank() {
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String yesterday = LocalDate.now().minusDays(1).format(DateTimeFormatter.ofPattern("yyyyMMdd"));

        String todayKey = RANK_RISE_PREFIX + today;
        String yesterdayKey = RANK_RISE_PREFIX + yesterday;
        String diffKey = "song:rise_diff:" + today;

        // 1. 计算差值并存入 diffKey (仅用于排序)
        redisTemplate.opsForZSet().unionAndStore(todayKey, Collections.singleton(yesterdayKey), diffKey,
                Aggregate.SUM, Weights.of(1.0, -1.0));

        // 2. 获取差值最大的前 100 名 ID
        Set<String> idsStr = redisTemplate.opsForZSet().reverseRange(diffKey, 0, 99);
        if (CollectionUtils.isEmpty(idsStr)) return new ArrayList<>();

        List<Long> ids = idsStr.stream().map(Long::valueOf).collect(Collectors.toList());
        List<Song> songs = this.listByIds(ids);

        // 3. 关键：修正显示的分数
        Map<Long, Song> map = songs.stream().collect(Collectors.toMap(Song::getId, s -> s));
        List<Song> sortedList = new ArrayList<>();

        for (String idStr : idsStr) {
            Long id = Long.valueOf(idStr);
            if (map.containsKey(id)) {
                Song song = map.get(id);
                // 获取今日真实的增量（从今日 Key 中读，而不是从 diffKey 读）
                Double todayScore = redisTemplate.opsForZSet().score(todayKey, idStr);
                // 暂时把这个值存入 playCount 字段供前端显示（或者存入 VO）
                song.setPlayCount(todayScore != null ? todayScore.longValue() : 0L);
                sortedList.add(song);
            }
        }
        return sortedList;
    }

    /**
     * 3. 通用 ZSet 获取逻辑 (热歌榜直接调用)
     */
    private List<Song> getSongsFromZSet(String zsetKey) {
        Set<String> idsStr = redisTemplate.opsForZSet().reverseRange(zsetKey, 0, 99);
        return getOrderedSongsByIds(idsStr);
    }

    /**
     * 核心辅助：批量查库并恢复 Redis 排序
     */
    private List<Song> getOrderedSongsByIds(Set<String> idsStr) {
        if (CollectionUtils.isEmpty(idsStr)) return new ArrayList<>();

        List<Long> ids = idsStr.stream().map(Long::valueOf).collect(Collectors.toList());
        // SELECT * FROM music_song WHERE id IN (...)
        List<Song> songs = this.listByIds(ids);

        // 恢复 Redis 中的权重顺序
        Map<Long, Song> map = songs.stream().collect(Collectors.toMap(Song::getId, s -> s));
        List<Song> sortedList = new ArrayList<>();
        for (Long id : ids) {
            if (map.containsKey(id)) {
                sortedList.add(map.get(id));
            }
        }
        return sortedList;
    }

    /**
     * 4. 播放计数与榜单更新 (带防刷锁)
     */
    @Async("musicExecutor")
    @Override
    public void incrementSongPlayCount(Long songId, Long userId, String ip) {
        String identity = (userId != null) ? "u_" + userId : "ip_" + ip;
        String lockKey = "song:played_lock:" + songId + ":" + identity;

        // 1. 防刷校验
        if (redisTemplate.hasKey(lockKey)) return;

        // 2. 只维护 ZSet
        // 热歌榜 (总榜)
        redisTemplate.opsForZSet().incrementScore("song:total_play_rank", songId.toString(), 1);
        // 飙升榜 (今日增量)
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        redisTemplate.opsForZSet().incrementScore("song:rise_rank:" + today, songId.toString(), 1);

        // 3. 设置防刷锁
        redisTemplate.opsForValue().set(lockKey, "1", 60, TimeUnit.SECONDS);

        // 2. 写入全量流水 (用于足迹查询)
        listenLogMapper.insert(new ListenLog(userId, songId, ip));

        // 3. 更新个人听歌排行汇总表 (支撑 UserHomeVO)
        if (userId != null) {
            userSongStatsMapper.upsertStats(userId, songId);
            // 4. 🔥 关键修复：累加用户表的累计听歌总数
            // 使用 MyBatis-Plus 的 UpdateWrapper 实现原子自增
            userMapper.update(null, new UpdateWrapper<User>()
                    .setSql("listen_count = listen_count + 1")
                    .eq("id", userId));
        }
    }

}