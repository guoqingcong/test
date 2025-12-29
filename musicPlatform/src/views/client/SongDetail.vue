<template>
  <div class="song-detail-page">
    <div class="content-layout" v-if="song">
      <div class="left-col">
        <div class="disc-container">
          <div class="needle" :class="{ playing: isPlaying }"></div>
          <div class="disc" :class="{ rotating: isPlaying }">
            <img :src="song.cover || 'default_cover.png'" class="cover-img" />
          </div>
        </div>

        <div class="actions">
          <el-button-group>
            <el-button type="primary" @click="playNow">
              <el-icon><VideoPlay /></el-icon> 播放
            </el-button>
            <el-button @click="addToPlaylist">
              <el-icon><Plus /></el-icon> 添加
            </el-button>
            <el-button @click="handleFavorite">
              <el-icon><FolderAdd /></el-icon> 收藏
            </el-button>
            <el-button>
              <el-icon><Download /></el-icon> 下载
            </el-button>
          </el-button-group>
        </div>
      </div>

      <div class="right-col">
        <div class="header">
          <el-tag type="danger" effect="dark">单曲</el-tag>
          <h1 class="title">{{ song.title }}</h1>
        </div>

        <div class="meta">
          <p>
            歌手：
            <template v-if="Array.isArray(song.artistName)">
              <span v-for="(name, index) in song.artistName" :key="index">
                <span
                  class="link"
                  @click="toArtistDetail(song.artistId[index])"
                >
                  {{ name }}
                </span>
                <span v-if="index < song.artistName.length - 1"> / </span>
              </span>
            </template>
            <template v-else>
              <span class="link" @click="toArtistDetail(song.artistId)">
                {{ song.artistName }}
              </span>
            </template>
          </p>
          <p>
            专辑：
            <!-- 专辑部分：完全复用歌手的逻辑，适配数组/非数组格式 -->
            <template v-if="Array.isArray(song.albumName)">
              <span v-for="(album, index) in song.albumName" :key="index">
                <!-- 若专辑也需要跳转详情，可类似歌手添加 @click 事件，替换为专辑对应的跳转方法和id -->
                <span class="link" @click="toAlbumDetail(song.albumId[index])">
                  {{ album }}
                </span>
                <!-- 最后一个专辑后不显示分隔符 -->
                <span v-if="index < song.albumName.length - 1"> / </span>
              </span>
            </template>
            <template v-else>
              <span class="link" @click="toAlbumDetail(song.albumId)">
                {{ song.albumName }}
              </span>
            </template>
          </p>
        </div>

        <div class="lyrics-wrapper" :class="{ expanded: isLyricsExpanded }">
          <div v-if="!parsedLyrics.length" class="no-lyric">暂无歌词</div>

          <div v-else class="lyric-scroll" ref="lyricBox">
            <p
              v-for="(line, index) in parsedLyrics"
              :key="index"
              :class="{ current: index === currentLyricIndex }"
              @click="seekTo(line.time)"
            >
              {{ line.text }}
            </p>
          </div>
        </div>

        <div
          class="expand-btn"
          @click="isLyricsExpanded = !isLyricsExpanded"
          v-if="parsedLyrics.length > 10"
        >
          {{ isLyricsExpanded ? '收起' : '展开' }}
          <el-icon
            ><component :is="isLyricsExpanded ? 'ArrowUp' : 'ArrowDown'"
          /></el-icon>
        </div>

        <!-- 🔥 新增：统一评论组件 -->
        <div id="comment-section">
          <!-- <CommentSection :id="song.id" /> -->
          <CommentSection v-if="song.id" type="SONG" :targetId="song.id" />
        </div>
      </div>
    </div>
  </div>
  <AddToPlaylistDialog ref="addDialogRef" />
</template>

<script setup>
import { ref, computed, onMounted, watch, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import {
  VideoPlay,
  Plus,
  Download,
  ArrowDown,
  ArrowUp,
  FolderAdd, // Import FolderAdd
} from '@element-plus/icons-vue'
import { usePlayerStore } from '@/store/playerStore'
import { useRouter } from 'vue-router'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'
import AddToPlaylistDialog from '@/components/AddToPlaylistDialog.vue'
import CommentSection from '@/components/CommentSection.vue' // 引入评论组件

const addDialogRef = ref(null)
const router = useRouter() // 确保实例化

// 当用户点击“收藏”或“+”时
const handleAddToPlaylist = () => {
  if (!playerStore.currentSong) return
  addDialogRef.value.open(playerStore.currentSong.id)
}

const handleFavorite = () => {
  if (song.value) {
    addDialogRef.value.open(song.value.id)
  }
}

const route = useRoute()
const playerStore = usePlayerStore()

// 状态定义
const song = ref(null)
// comments, totalComments, commentContent 移除，交由组件处理
const isLyricsExpanded = ref(false)
const currentLyricIndex = ref(0)
const lyricBox = ref(null) // 绑定 DOM

// 计算属性：当前页面显示的歌曲是否正在播放
const isPlaying = computed(() => {
  return playerStore.isPlaying && playerStore.currentSong?.id === song.value?.id
})

// 新增：获取对应的 Artist ID
const getArtistId = (index) => {
  if (Array.isArray(song.value.artistId)) {
    return song.value.artistId[index]
  }
  return song.value.artistId
}

// 新增：跳转方法
const toArtistDetail = (id) => {
  if (id) router.push(`/artist/${id}`)
}
const toAlbumDetail = (id) => {
  if (id) router.push(`/album/${id}`)
}

// --- 数据加载逻辑 ---
const loadData = async (targetId) => {
  // 如果没传 targetId，就取路由当前的 id
  const id = targetId || route.params.id
  if (!id) return

  try {
    const res = await request.get(`/api/client/song/${id}`)
    if (res.code === 200) {
      song.value = res.data.song
      console.log('歌曲信息', song.value)

      // 重置歌词状态
      currentLyricIndex.value = 0
      // 如果当前页面加载的歌正在播放，尝试同步进度；否则归零
      if (playerStore.currentSong?.id === song.value.id) {
        syncLyricIndex(playerStore.currentTime)
      }
    }
  } catch (e) {
    console.error(e)
  }
}

// postComment 移除，交由组件处理

// --- 歌词逻辑 ---
const parsedLyrics = computed(() => {
  if (!song.value?.lyrics) return []
  return parseLrc(song.value.lyrics)
})

watch(
  () => playerStore.currentTime,
  (newTime) => {
    // 如果页面展示的歌 != 正在播放的歌，直接忽略，不滚动歌词
    if (!song.value || playerStore.currentSong?.id !== song.value.id) return

    syncLyricIndex(newTime)
  }
)

const syncLyricIndex = (time) => {
  if (!parsedLyrics.value.length) return

  // 查找当前高亮行
  const idx = parsedLyrics.value.findIndex((item, i) => {
    const next = parsedLyrics.value[i + 1]
    return time >= item.time && (!next || time < next.time)
  })

  if (idx !== -1 && idx !== currentLyricIndex.value) {
    currentLyricIndex.value = idx
    // 自动滚动 (保持高亮行在中间)
    scrollToCurrentLyric()
  }
}

const scrollToCurrentLyric = () => {
  if (!lyricBox.value) return
  const p = lyricBox.value.querySelectorAll('p')[currentLyricIndex.value]
  if (p) {
    p.scrollIntoView({ behavior: 'smooth', block: 'center' })
  }
}

// 简单的 seek 功能 (目前仅作为 placeholder，若需真实 seek 需联动 playerStore 或 BottomPlayer)
const seekTo = (time) => {
  // playerStore.seek(time) // 假设 store 有 seek 方法
  console.log('Seek to:', time)
}

// --- 交互逻辑 ---
const playNow = () => {
  playerStore.playSong(song.value)
}

const addToPlaylist = () => {
  playerStore.addToQueue(song.value)
  ElMessage.success('已添加到播放列表')
}

// 辅助函数
const getArtistName = (name) => (Array.isArray(name) ? name.join(' / ') : name)

const parseLrc = (lrc) => {
  if (!lrc) return []
  const lines = lrc.split('\n')
  const arr = []
  const timeReg = /\[(\d{2}):(\d{2})\.(\d{2,3})\]/
  lines.forEach((line) => {
    const match = timeReg.exec(line)
    if (match && line.replace(timeReg, '').trim()) {
      const min = parseInt(match[1])
      const sec = parseInt(match[2])
      const ms = parseInt(match[3])
      const time = min * 60 + sec + ms / 1000
      arr.push({ time, text: line.replace(timeReg, '').trim() })
    }
  })
  return arr
}

// --- 生命周期 ---
onMounted(() => {
  loadData()
})

watch(
  () => route.params.id,
  (newId) => {
    if (newId) {
      loadData(newId)
    }
  }
)
</script>

<style scoped>
.song-detail-page {
  padding: 30px;
}
.content-layout {
  max-width: 980px;
  margin: 0 auto;
  display: flex;
  gap: 60px;
}

/* 左侧 */
.left-col {
  width: 300px;
  text-align: center;
}
.disc-container {
  position: relative;
  width: 260px;
  height: 260px;
  margin: 0 auto 30px;
}
.disc {
  width: 100%;
  height: 100%;
  border-radius: 50%;
  background: #000;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 8px solid #ddd;
}
.cover-img {
  width: 180px;
  height: 180px;
  border-radius: 50%;
  object-fit: cover;
}
.rotating {
  animation: rotate 20s linear infinite;
}
@keyframes rotate {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}

/* 右侧 */
.right-col {
  flex: 1;
}
.title {
  font-size: 26px;
  margin-left: 10px;
  display: inline-block;
}
.meta {
  margin: 15px 0;
  color: #666;
  font-size: 13px;
}
.meta p {
  margin: 5px 0;
}
/* 确保 link 类有手型和 hover 效果 */
.link {
  color: #0c73c2;
  cursor: pointer;
}
.link:hover {
  text-decoration: underline;
}

/* 歌词 */
.lyrics-wrapper {
  margin-top: 30px;
  overflow: hidden;
  height: 300px; /* 默认折叠高度 */
  transition: height 0.3s;
  mask-image: linear-gradient(
    to bottom,
    transparent,
    black 10%,
    black 90%,
    transparent
  );
}
.lyrics-wrapper.expanded {
  height: auto;
  max-height: none;
  mask-image: none;
}
.lyric-scroll p {
  height: 32px;
  line-height: 32px;
  color: #333;
  font-size: 14px;
  transition: all 0.2s;
  cursor: pointer; /* 增加手型，暗示可点击 */
}
.lyric-scroll p:hover {
  color: #000;
}
.lyric-scroll p.current {
  color: #c20c0c;
  font-size: 16px;
  font-weight: bold;
}
.expand-btn {
  color: #0c73c2;
  cursor: pointer;
  margin-top: 10px;
  font-size: 13px;
}

/* 评论区容器 */
#comment-section {
  margin-top: 50px;
}
</style>
