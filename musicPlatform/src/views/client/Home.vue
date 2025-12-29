<template>
  <div class="home-page">
    <el-carousel trigger="click" height="320px" class="banner-carousel">
      <el-carousel-item v-for="item in banners" :key="item.id">
        <div
          class="banner-wrapper"
          :style="{ backgroundImage: `url(${item.imageUrl})` }"
        >
          <img :src="item.imageUrl" class="banner-img" />
        </div>
      </el-carousel-item>
    </el-carousel>

    <div class="content-wrapper">
      <div class="section">
        <div class="section-header">
          <h2 class="title"><span class="red-dot"></span>推荐歌单</h2>
          <span class="more" @click="$router.push('/playlist')">更多 ></span>
        </div>
        <div class="playlist-grid">
          <div
            v-for="item in recommendPlaylists"
            :key="item.id"
            class="card"
            @click="toPlaylist(item.id)"
          >
            <div class="cover-box">
              <img :src="item.cover" loading="lazy" />
              <div class="listen-count">
                <el-icon><Headset /></el-icon> {{ formatCount(item.playCount) }}
              </div>
            </div>
            <div class="name">{{ item.title }}</div>
          </div>
        </div>
      </div>

      <div class="section">
        <div class="section-header">
          <h2 class="title"><span class="red-dot"></span>新歌速递</h2>
          <span class="more" @click="$router.push('/discovery')">更多 ></span>
        </div>
        <div class="song-grid">
          <div v-for="song in newSongs" :key="song.id" class="song-card">
            <div class="cover-wrapper" @click="toSongDetail(song.id)">
              <img :src="song.cover" loading="lazy" />
              <div class="play-overlay">
                <el-icon><VideoPlay /></el-icon>
              </div>
            </div>
            <div class="song-info">
              <div
                class="song-name"
                @click="toSongDetail(song.id)"
                :title="song.title"
              >
                {{ song.title }}
              </div>
              <div class="song-artist">
                {{ getArtistName(song.artistName) }}
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { VideoPlay, Headset } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { getRecommendPlaylists } from '@/api/modules/client'

const router = useRouter()
const banners = ref([])
const newSongs = ref([])
// 模拟推荐歌单数据 (后续可从后端获取)
const recommendPlaylists = ref([])

onMounted(async () => {
  try {
    // 🔥 并行发送请求：同时获取"Banner/新歌"和"热门歌单"
    const [homeRes, playlistRes] = await Promise.all([
      request.get('/api/client/home'), // 保持原有的获取 Banner 和新歌的接口
      getRecommendPlaylists(10)        // 获取前 10 个播放量最高的歌单
    ])

    // 处理 Banner 和新歌
    if (homeRes.code === 200) {
      banners.value = homeRes.data.banners
      newSongs.value = homeRes.data.newSongs
    }

    // 🔥 处理推荐歌单 (不再使用模拟数据)
    if (playlistRes.code === 200) {
      recommendPlaylists.value = playlistRes.data
    }
  } catch (e) {
    console.error('首页数据加载失败', e)
  }
})

// 🔥 跳转逻辑
const toSongDetail = (id) => {
  router.push(`/song/${id}`)
}
const toPlaylist = (id) => {
  router.push(`/playlist/${id}`)
}

const getArtistName = (name) => (Array.isArray(name) ? name.join(' / ') : name)
const formatCount = (num) =>
  num > 10000 ? (num / 10000).toFixed(1) + '万' : num
</script>

<style scoped>
.banner-carousel {
  margin-bottom: 30px;
}
/* 模糊背景效果 */
.banner-wrapper {
  width: 100%;
  height: 100%;
  display: flex;
  justify-content: center;
  background-size: cover;
  background-position: center;
  backdrop-filter: blur(20px);
}
.banner-img {
  height: 100%;
  max-width: 1200px;
  object-fit: contain;
}

.content-wrapper {
  max-width: 980px;
  margin: 0 auto;
  background: #fff;
  padding: 20px 40px;
  border: 1px solid #d3d3d3;
  min-height: 500px;
}

.section {
  margin-bottom: 40px;
}
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  border-bottom: 2px solid #c10d0c;
  padding-bottom: 5px;
  margin-bottom: 20px;
}
.title {
  font-size: 20px;
  font-weight: normal;
  display: flex;
  align-items: center;
}
.red-dot {
  display: inline-block;
  width: 14px;
  height: 14px;
  border-radius: 50%;
  border: 4px solid #c10d0c;
  margin-right: 10px;
  box-sizing: border-box;
}
.more {
  font-size: 12px;
  color: #666;
  cursor: pointer;
}
.more:hover {
  text-decoration: underline;
}

/* 歌单 Grid */
.playlist-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 20px;
}
.card {
  cursor: pointer;
}
.cover-box {
  position: relative;
  width: 100%;
  aspect-ratio: 1/1;
  border: 1px solid #ccc;
  margin-bottom: 8px;
}
.cover-box img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.listen-count {
  position: absolute;
  bottom: 0;
  left: 0;
  width: 100%;
  background: rgba(0, 0, 0, 0.5);
  color: #ccc;
  font-size: 12px;
  padding: 2px 5px;
  display: flex;
  align-items: center;
  gap: 4px;
  box-sizing: border-box;
}
.name {
  font-size: 14px;
  color: #000;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  line-clamp: 2;
  -webkit-box-orient: vertical;
}
.name:hover {
  text-decoration: underline;
}

/* 新歌 Grid */
/* 新歌/歌单网格布局 */
.song-grid, .playlist-grid { 
  display: grid; 
  /* 自动填充，最小宽度 150px，解决了大屏小屏适配问题 */
  grid-template-columns: repeat(auto-fill, minmax(150px, 1fr)); 
  gap: 20px; 
}
.cover-wrapper {
  position: relative;
  width: 100%;
  aspect-ratio: 1/1;
  border: 1px solid #d5d5d5;
  cursor: pointer;
  overflow: hidden;
}
/* 🔥 核心修复：封面容器强制正方形 */
.cover-wrapper, .cover-box { 
  position: relative; 
  width: 100%; 
  aspect-ratio: 1 / 1; /* 强制 1:1 比例 */
  border-radius: 8px; 
  overflow: hidden; 
  margin-bottom: 8px; 
  border: 1px solid #eee;
}

/* 🔥 核心修复：图片填充模式 */
.cover-wrapper img, .cover-box img { 
  width: 100%; 
  height: 100%; 
  object-fit: cover; /* 裁剪图片，保证填满且不变形 */
  display: block;
}
.cover-wrapper img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center;
  transition: transform 0.3s;
  display: block;
}
.cover-wrapper:hover img {
  transform: scale(1.1);
}
.play-overlay {
  position: absolute;
  bottom: 5px;
  right: 5px;
  color: rgba(255, 255, 255, 0.8);
  font-size: 24px;
  border: 2px solid rgba(255, 255, 255, 0.8);
  border-radius: 50%;
  width: 30px;
  height: 30px;
  display: none;
  align-items: center;
  justify-content: center;
}
.cover-wrapper:hover .play-overlay {
  display: flex;
}

.song-info {
  margin-top: 8px;
}
.song-name {
  font-size: 14px;
  color: #333;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  cursor: pointer;
}
.song-name:hover {
  text-decoration: underline;
}
.song-artist {
  font-size: 12px;
  color: #666;
  margin-top: 2px;
}
</style>
