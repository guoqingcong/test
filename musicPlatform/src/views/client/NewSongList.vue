<template>
  <div class="new-song-page">
    <div class="header-container">
      <div class="tab-type">
        <span 
          v-for="item in areas" 
          :key="item.value"
          class="tab-item"
          :class="{ active: currentArea === item.value }"
          @click="changeArea(item.value)"
        >
          {{ item.label }}
        </span>
      </div>
      
      <div class="action-btns">
        <el-button type="primary" round icon="VideoPlay" @click="playAll">
          播放全部
        </el-button>
        <!-- <el-button round icon="FolderAdd">收藏全部</el-button> -->
      </div>
    </div>

    <div class="song-grid-container" v-loading="loading">
      <div class="song-grid">
        <div 
          v-for="song in songs" 
          :key="song.id" 
          class="song-card"
          @click="goToDetail(song.id)"
        >
          <div class="cover-box">
            <el-image :src="song.cover || 'default_cover.png'" lazy class="cover-img" fit="cover"/>
            
            <div class="hover-mask">
              <el-icon class="play-icon" @click.stop="playOne(song)"><VideoPlay /></el-icon>
            </div>
          </div>

          <div class="info-box">
            <div class="song-title" :title="song.title">{{ song.title }}</div>
            <div class="artist-name" :title="getArtistName(song.artistName)">
              {{ getArtistName(song.artistName) }}
            </div>
          </div>
        </div>
      </div>
      
      <el-empty v-if="!loading && songs.length === 0" description="暂无新歌" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router' // 引入路由
import { VideoPlay, FolderAdd } from '@element-plus/icons-vue'
import { usePlayerStore } from '@/store/playerStore'
import { getNewSongs } from '@/api/modules/client' // 确保你之前封装了这个接口

const router = useRouter()
const playerStore = usePlayerStore()

// 常量定义
const areas = [
  { label: '全部', value: '全部' },
  { label: '华语', value: '华语' },
  { label: '欧美', value: '欧美' },
  { label: '韩国', value: '韩语' }, 
  { label: '日本', value: '日语' }
]

const currentArea = ref('全部')
const songs = ref([])
const loading = ref(false)

// 跳转详情页
const goToDetail = (id) => {
  router.push(`/song/${id}`)
}

// 加载数据
const loadSongs = async () => {
  loading.value = true
  try {
    let paramsJson = ''
    if (currentArea.value !== '全部') {
      const searchObj = { '语种': currentArea.value }
      paramsJson = JSON.stringify(searchObj)
    }
    const res = await getNewSongs(paramsJson)
    if (res.code === 200) {
      songs.value = res.data
    }
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

const changeArea = (areaValue) => {
  if (currentArea.value === areaValue) return
  currentArea.value = areaValue
  loadSongs()
}

// 播放全部
const playAll = () => {
  if (!songs.value.length) return
  playerStore.createQueueFromPlaylist('新歌速递', songs.value)
}

// 播放单曲
const playOne = (song) => {
  playerStore.playSong(song)
}

// 工具函数
const getArtistName = (name) => {
  if (!name) return '未知歌手'
  return Array.isArray(name) ? name.join(' / ') : name
}

onMounted(loadSongs)
</script>

<style scoped>
.new-song-page {
  max-width: 1100px;
  margin: 20px auto;
  padding: 30px;
  background: #fff;
  min-height: 600px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0,0,0,0.05);
}

.header-container {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 30px;
  padding-bottom: 15px;
  border-bottom: 1px solid #eee;
}

.tab-type {
  display: flex;
  gap: 24px;
}
.tab-item {
  font-size: 16px;
  color: #666;
  cursor: pointer;
  position: relative;
  transition: all 0.3s;
}
.tab-item:hover { color: #333; }
.tab-item.active {
  font-weight: 600;
  color: #000;
  font-size: 18px;
}
.tab-item.active::after {
  content: '';
  position: absolute;
  bottom: -6px;
  left: 50%;
  transform: translateX(-50%);
  width: 20px;
  height: 3px;
  background-color: #c20c0c;
  border-radius: 2px;
}

/* --- 网格布局 --- */
.song-grid {
  display: grid;
  /* 固定 5 列，必须结合下面的 min-width: 0 才能生效 */
  grid-template-columns: repeat(5, 1fr);
  gap: 30px 20px;
}

.song-card {
  width: 100%;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  
  /* 🔥🔥🔥 核心修复：防止长歌名撑大格子 🔥🔥🔥 */
  min-width: 0; 
  /* 或者使用 overflow: hidden; 也可以，但 min-width: 0 是 Grid 标准解法 */
}

/* 封面容器 */
.cover-box {
  width: 100%;
  /* 强制正方形 */
  aspect-ratio: 1 / 1; 
  position: relative;
  border-radius: 6px;
  overflow: hidden; 
  border: 1px solid #f0f0f0;
  background: #fafafa;
}

/* Element Plus 图片组件样式 */
.cover-img {
  width: 100%;
  height: 100%;
  display: block;
}

/* 悬浮遮罩 */
.hover-mask {
  position: absolute;
  top: 0; left: 0; right: 0; bottom: 0;
  background: rgba(0,0,0,0.3);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.3s ease;
  z-index: 2;
}

.cover-box:hover .hover-mask {
  opacity: 1;
}

.play-icon {
  font-size: 40px;
  color: rgba(255,255,255,0.9);
  transition: transform 0.2s;
  cursor: pointer;
}
.play-icon:hover {
  transform: scale(1.1);
  color: #fff;
}

/* 信息区域 */
.info-box {
  margin-top: 10px;
}

.song-title {
  font-size: 14px;
  color: #333;
  line-height: 1.4;
  margin-bottom: 4px;
  
  /* 长文本省略 */
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.song-card:hover .song-title {
  color: #000;
}

.artist-name {
  font-size: 12px;
  color: #999;
  
  /* 长文本省略 */
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.artist-name:hover {
  color: #666;
}
</style>