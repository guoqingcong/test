package com.example.demo.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.io.FileUtil;
import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.demo.dao.AlbumMapper;
import com.example.demo.dao.ArtistMapper;
import com.example.demo.dao.SongArtistMapper;
import com.example.demo.dao.SongMapper;
import com.example.demo.entity.Album;
import com.example.demo.entity.Artist;
import com.example.demo.entity.Song;
import com.example.demo.entity.SongArtist;
import com.example.demo.service.ArtistService;
import com.example.demo.service.FileService;
import com.example.demo.service.dto.ArtistDetailVO;
import com.example.demo.service.dto.ArtistExcelVO;
import com.example.demo.service.dto.ArtistQueryDTO;
import com.example.demo.service.dto.FileUploadResult;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.Serializable;
import java.net.URLEncoder;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class ArtistServiceImpl extends ServiceImpl<ArtistMapper, Artist> implements ArtistService {

    @Autowired
    private FileService fileService;

    @Autowired
    private SongArtistMapper songArtistMapper;
    @Autowired
    private StringRedisTemplate redisTemplate; // 注入 Redis

    @Autowired
    private SongMapper songMapper;

    @Autowired
    private AlbumMapper albumMapper;


    /**
     * 重写删除逻辑，增加检查
     */
    @Override
    public boolean removeById(Serializable id) {
        // 1. 检查关联表
        QueryWrapper<SongArtist> query = new QueryWrapper<>();
        query.eq("artist_id", id);
        Long count = songArtistMapper.selectCount(query);

        if (count > 0) {
            // 只要有关联，哪怕歌曲已经下架了，也不准删歌手！
            // 管理员必须先把这些歌彻底删除 (delete)，或者编辑这些歌把这个歌手移除，才能删歌手。
            throw new RuntimeException("该歌手名下仍有 " + count + " 首歌曲（含下架/待审核），禁止删除！请先处理相关歌曲。");
        }

        return super.removeById(id);
    }


    @Override
    public List<Artist> searchArtists(String keyword) {
//        if (!StringUtils.hasText(keyword)) {
//            return Collections.emptyList();
//        }

        QueryWrapper<Artist> query = new QueryWrapper<>();
        // 🔥 只有当 keyword 有值时才加 like 条件
        // 如果 keyword 为空，就直接查前 10 条（热门歌手）
        if (StringUtils.hasText(keyword)) {
            query.like("name", keyword);
        }
        // 限制返回前10条，防止数据量过大
        query.last("LIMIT 10");
        // 性能优化：只需要 ID, Name, Avatar 字段即可
        query.select("id", "name", "avatar");

        return this.list(query);
    }

//    @Override
//    public Page<Artist> pageArtists(ArtistQueryDTO query) {
//        Page<Artist> page = new Page<>(
//                query.getPage() == null ? 1 : query.getPage(),
//                query.getSize() == null ? 10 : query.getSize()
//        );
//
//        QueryWrapper<Artist> wrapper = new QueryWrapper<>();
//        if (StringUtils.hasText(query.getName())) {
//            wrapper.like("name", query.getName());
//        }
//        // 🔥🔥🔥 新增：地区筛选 (精确匹配) 🔥🔥🔥
//        if (StringUtils.hasText(query.getRegion())) {
//            wrapper.eq("region", query.getRegion());
//        }
//        wrapper.orderByDesc("create_time");
//
//        return this.page(page, wrapper);
//    }


    @Override
    public Page<Artist> pageArtists(ArtistQueryDTO query) {
        // 1. 分页查询主表 (第 1 次查库)
        Page<Artist> page = new Page<>(
                query.getPage() == null ? 1 : query.getPage(),
                query.getSize() == null ? 10 : query.getSize()
        );

        QueryWrapper<Artist> wrapper = new QueryWrapper<>();
        if (StringUtils.hasText(query.getName())) {
            wrapper.like("name", query.getName());
        }
        if (StringUtils.hasText(query.getRegion())) {
            wrapper.eq("region", query.getRegion());
        }
        wrapper.orderByDesc("create_time");

        this.page(page, wrapper);

        // 如果没数据直接返回
        List<Artist> artists = page.getRecords();
        if (artists == null || artists.isEmpty()) {
            return page;
        }

        // ================================================================
        // 🔥🔥🔥 性能优化：批量统计歌曲数量 (避免循环查库) 🔥🔥🔥
        // ================================================================

        // 1. 提取当前页歌手 ID
        List<Long> artistIds = artists.stream().map(Artist::getId).collect(Collectors.toList());

        // 2. 构造聚合查询 (第 2 次查库)
        // SQL 逻辑: SELECT artist_id, COUNT(*) as count FROM music_song_artist WHERE artist_id IN (...) GROUP BY artist_id
        QueryWrapper<SongArtist> countWrapper = new QueryWrapper<>();
        countWrapper.select("artist_id", "count(*) as total"); // 指定查询列
        countWrapper.in("artist_id", artistIds);
        countWrapper.groupBy("artist_id");

        // 使用 selectMaps 返回 Map 列表 [{artist_id: 1, total: 5}, {artist_id: 2, total: 3}]
        List<Map<String, Object>> countList = songArtistMapper.selectMaps(countWrapper);

        // 3. 将结果转为 Map<Long, Long> 方便快速查找
        // key: artistId, value: songCount
        Map<Long, Long> countMap = new HashMap<>();
        if (countList != null) {
            for (Map<String, Object> map : countList) {
                Long aid = (Long) map.get("artist_id");
                Long total = (Long) map.get("total");
                countMap.put(aid, total);
            }
        }

        // 4. 内存填装
        for (Artist artist : artists) {
            // 如果 map 里有就取值，没有默认为 0
            artist.setSongCount(countMap.getOrDefault(artist.getId(), 0L));
        }

        return page;
    }

    // ===================== 核心：异步导入方法（主导） =====================
    @Override
    @Async // 异步执行，避免阻塞请求线程
    public void importArtistsAsync(File tempFile, String taskId) {
        // 定义Redis Key（有效期1小时）
        String progressKey = "task:progress:" + taskId;
        String errorKey = "task:error:" + taskId;
        String resultKey = "task:result:" + taskId;

        try {
            // 1. 读取Excel文件
            List<ArtistExcelVO> list = EasyExcel.read(tempFile)
                    .head(ArtistExcelVO.class)
                    .sheet()
                    .doReadSync();

            int total = list.size();
            int current = 0;
            int successCount = 0;    // 成功导入数
            int failCount = 0;       // 处理失败数
            int skipCount = 0;       // 跳过数（空名/已存在）

            // 2. 初始化Redis进度和清空历史错误
            redisTemplate.opsForValue().set(progressKey, "0", 1, TimeUnit.HOURS);
            redisTemplate.delete(errorKey);

            // 3. 遍历处理每一条歌手数据
            for (ArtistExcelVO vo : list) {
                current++;
                try {
                    // 调用核心业务方法（单条事务，失败仅影响当前条）
                    boolean isSuccess = processSingleArtist(vo);
                    if (isSuccess) {
                        successCount++;
                        System.out.println("✅ 任务[" + taskId + "] 成功导入歌手：" + vo.getName());
                    } else {
                        skipCount++;
                        System.out.println("⚠️ 任务[" + taskId + "] 跳过歌手：" + vo.getName() + "（名称为空或已存在）");
                    }
                } catch (Exception e) {
                    // 单条处理异常（如文件处理失败、数据库异常）
                    failCount++;
                    String errorMsg = "❌ 任务[" + taskId + "] 导入歌手失败：" + vo.getName() + "，异常：" + e.getMessage();
                    System.err.println(errorMsg);
                    e.printStackTrace();
                    // 记录单条错误到Redis（列表存储，支持多错误查询）
                    redisTemplate.opsForList().rightPush(errorKey, errorMsg);
                }

                // 4. 更新Redis进度（卡在99%，避免提前显示100%）
                int percent = (int) ((double) current / total * 100);
                if (percent > 99) percent = 99;
                redisTemplate.opsForValue().set(progressKey, String.valueOf(percent), 1, TimeUnit.HOURS);
            }

            // 5. 导入完成：更新最终进度和统计结果
            redisTemplate.opsForValue().set(progressKey, "100", 1, TimeUnit.HOURS);
            String resultMsg = String.format("总条数：%d，成功：%d，失败：%d，跳过：%d", total, successCount, failCount, skipCount);
            redisTemplate.opsForValue().set(resultKey, resultMsg, 1, TimeUnit.HOURS);
            System.out.println("✅ 任务[" + taskId + "] 歌手导入完成：" + resultMsg);

        } catch (Exception e) {
            // 全局异常（Excel读取失败等严重错误）
            String errorMsg = "❌ 任务[" + taskId + "] 全局异常：" + e.getMessage();
            System.err.println(errorMsg);
            e.printStackTrace();
            // 标记进度为-1，表示导入异常终止
            redisTemplate.opsForValue().set(progressKey, "-1", 1, TimeUnit.HOURS);
            redisTemplate.opsForValue().set(errorKey, errorMsg, 1, TimeUnit.HOURS);
        } finally {
            // 无论成功/失败，删除临时文件
            if (tempFile.exists()) {
                FileUtil.del(tempFile);
                System.out.println("🗑️ 任务[" + taskId + "] 临时文件已删除：" + tempFile.getAbsolutePath());
            }
        }
    }

    // ===================== 同步导入方法（适配调用核心逻辑） =====================
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void importArtists(MultipartFile file) throws IOException {
        // 1. 将MultipartFile转为本地临时File
        File tempFile = File.createTempFile("artist-import-", ".xlsx");
        file.transferTo(tempFile);

        try {
            // 2. 读取Excel并调用核心业务逻辑（同步执行，无Redis进度）
            List<ArtistExcelVO> list = EasyExcel.read(tempFile)
                    .head(ArtistExcelVO.class)
                    .sheet()
                    .doReadSync();

            for (ArtistExcelVO vo : list) {
                processSingleArtist(vo); // 复用单条处理逻辑
            }
        } finally {
            // 3. 清理临时文件
            FileUtil.del(tempFile);
        }
    }

    // ===================== 核心复用：单条歌手处理逻辑（事务隔离） =====================
    /**
     * 处理单条歌手数据（独立事务，失败仅回滚当前条）
     * @param vo 歌手Excel导入VO
     * @return true=处理成功，false=跳过（空名/已存在）
     */
    @Transactional(rollbackFor = Exception.class)
    protected boolean processSingleArtist(ArtistExcelVO vo) {
        // 1. 必填校验：名称为空则跳过
        if (!StringUtils.hasText(vo.getName())) {
            return false;
        }

        // 2. 查重：已存在则跳过
        QueryWrapper<Artist> query = new QueryWrapper<>();
        query.eq("name", vo.getName());
        if (this.count(query) > 0) {
            System.out.println("歌手已存在，跳过: " + vo.getName());
            return false;
        }

        // 3. 构建歌手实体
        Artist artist = new Artist();
        artist.setName(vo.getName());
        artist.setRegion(StringUtils.hasText(vo.getRegion()) ? vo.getRegion() : "其他");
        artist.setDescription(vo.getDescription());

        // 4. 处理头像文件（本地路径转Web URL）
        if (StringUtils.hasText(vo.getAvatar())) {
            FileUploadResult coverResult = fileService.importLocalFile(
                    vo.getAvatar(),
                    "avatar",      // 分类：头像
                    vo.getName(),  // 歌手名（用于创建文件夹：uploads/avatar/周杰伦/）
                    null,          // 专辑名（歌手无专辑，传null）
                    vo.getName()   // 文件名（重命名为：周杰伦_UUID.jpg）
            );
            if (coverResult != null) {
                artist.setAvatar(coverResult.getUrl());
            }
        }

        // 5. 保存歌手（事务内执行，失败则回滚）
        this.save(artist);
        return true;
    }


    @Override
    public void exportArtists(HttpServletResponse response) throws IOException {
        // 1. 设置响应头
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("歌手列表", "UTF-8").replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

        // 2. 获取数据 (可以在这里加过滤条件)
        List<Artist> list = this.list();

        // 3. 数据转换 (Entity -> ExcelVO)
        List<ArtistExcelVO> exportList = list.stream().map(a -> {
            ArtistExcelVO vo = new ArtistExcelVO();
            BeanUtil.copyProperties(a, vo); // Hutool 属性拷贝
            return vo;
        }).collect(Collectors.toList());

        // 4. 写入流
        EasyExcel.write(response.getOutputStream(), ArtistExcelVO.class)
                .sheet("歌手数据")
                .doWrite(exportList);
    }

    @Override
    public void downloadTemplate(HttpServletResponse response) throws IOException {
        // 1. 设置响应头
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = URLEncoder.encode("歌手导入模板", "UTF-8").replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

        // 2. 创建示例数据
        ArtistExcelVO example = new ArtistExcelVO();
        example.setName("示例：陈奕迅");
        example.setRegion("华语");
        example.setDescription("著名男歌手...");
        example.setAvatar("D:\\Images\\eason.jpg");

        // 3. 写入流
        EasyExcel.write(response.getOutputStream(), ArtistExcelVO.class)
                .sheet("歌手导入模板")
                .doWrite(Collections.singletonList(example));
    }

    @Override
    public String removeBatchArtists(List<Long> ids) {
        int successCount = 0;
        int failCount = 0;
        StringBuilder failReason = new StringBuilder();

        for (Long id : ids) {
            try {
                // 调用单条删除 (removeById 内部有事务和检查逻辑)
                // 如果该歌手有歌，removeById 会抛出 RuntimeException
                this.removeById(id);
                successCount++;
                System.out.println("success id"+id);

            } catch (Exception e) {
                failCount++;
                // 记录一点错误日志，或者只统计数量
                System.out.println("fail id"+id);
                // 也可以根据 id 查名字记录下来，这里简单处理
            }
        }

        // 构造返回信息
        if (failCount == 0) {
            System.out.println("success");
            return "批量删除成功，共删除 " + successCount + " 位歌手。";
        } else {
            System.out.println("fail");
            return "操作完成：成功删除 " + successCount + " 位，跳过 " + failCount + " 位（因名下仍有歌曲）。";
        }
    }






















































    @Override
    public ArtistDetailVO getArtistDetail(Long artistId) {
        ArtistDetailVO vo = new ArtistDetailVO();

        // 1. 获取歌手信息
        vo.setArtist(this.getById(artistId));

        // 2. 热门歌曲：修复 MariaDB 语法错误
        // 移除 CAST({0} AS JSON)，直接传入 artistId
        // 如果 artist_id 数组里存的是数字，直接传数字字符串即可
        vo.setHotSongs(songMapper.selectList(new QueryWrapper<Song>()
                .apply("JSON_CONTAINS(artist_id, {0})", String.valueOf(artistId))
                .eq("status", 1)
                .orderByDesc("play_count")
                .last("LIMIT 50")));

        // 3. 专辑列表：同步修复
        vo.setAlbums(albumMapper.selectList(new QueryWrapper<Album>()
                .apply("JSON_CONTAINS(artist_id, {0})", String.valueOf(artistId))
                .orderByDesc("release_date")));


        // 填充相似歌手
        vo.setSimilarArtists(this.getSimilarArtists(artistId));

        return vo;
    }

    @Override
    public List<Album> getAlbumsByArtistId(Long artistId) {
        // 同样利用 Album 表中的 artist_id JSON 字段进行查询
        QueryWrapper<Album> albumQuery = new QueryWrapper<>();

        // 🔥 修复点：移除 CAST({0} AS JSON)，直接传入字符串化的 ID
        // MariaDB 的 JSON_CONTAINS 第二个参数只需要是一个合法的 JSON 字符串
        albumQuery.apply("JSON_CONTAINS(artist_id, {0})", String.valueOf(artistId))
                .orderByDesc("release_date");

        return albumMapper.selectList(albumQuery);
    }


    @Override
    public List<Artist> getSimilarArtists(Long artistId) {
        // 1. 先获取当前歌手的 region 信息
        Artist currentArtist = this.getById(artistId);
        if (currentArtist == null || !StringUtils.hasText(currentArtist.getRegion())) {
            return Collections.emptyList();
        }

        // 2. 查询同 region 的其他歌手
        QueryWrapper<Artist> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("region", currentArtist.getRegion()) // 匹配相同区域
                .ne("id", artistId)                     // 排除当前歌手自己
                .last("ORDER BY RAND() LIMIT 6");       // 随机抽取6位 (MariaDB/MySQL 语法)

        return this.list(queryWrapper);
    }

}