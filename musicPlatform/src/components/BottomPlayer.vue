<template>
  <div
    class="bottom-player"
    :class="{ hidden: isHidden && !isLocked }"
    @mouseenter="onMouseEnter"
    @mouseleave="onMouseLeave"
  >
    <!-- 播放列表面板 -->
    <transition name="slide-fade">
      <div v-show="panelVisible" class="playlist-panel" ref="panelRef">
        <div class="panel-header">
          <div class="header-left">
            <h3>
              播放列表
              <span class="count">({{ playerStore.playlist.length }})</span>
            </h3>
            <div class="header-actions">
              <span @click="clearAllQueues" title="清除所有队列内容"
                ><el-icon><Delete /></el-icon> 清除</span
              >
            </div>
          </div>
          <div class="header-right">
            <h3>{{ currentSongSafe.title }}</h3>
            <el-icon class="close-btn" @click="panelVisible = false"
              ><Close
            /></el-icon>
          </div>
        </div>

        <div class="panel-body">
          <div class="list-container">
            <!-- 队列标签页 -->
            <div class="queue-tabs">
              <el-scrollbar>
                <div class="tab-wrapper">
                  <div
                    v-for="q in playerStore.queues"
                    :key="q.id"
                    class="queue-tab"
                    :class="{ active: q.id === playerStore.currentQueueId }"
                    :title="q.name"
                    @click="playerStore.switchQueue(q.id)"
                  >
                    <span class="tab-name">{{ q.name }}</span>
                    <span class="tab-count">{{ q.songs.length }}</span>
                    <el-icon
                      v-if="q.id !== 'default'"
                      class="tab-close"
                      @click.stop="playerStore.removeQueue(q.id)"
                      ><Close
                    /></el-icon>
                  </div>
                  <div
                    class="queue-tab add-btn"
                    @click="createNewEmptyQueue"
                    title="新建空列表"
                  >
                    <el-icon><Plus /></el-icon>
                  </div>
                </div>
              </el-scrollbar>
            </div>

            <!-- 操作栏 -->
            <div class="list-action-bar">
              <span class="info-text"
                >共 {{ playerStore.playlist.length }} 首</span
              >
              <div class="action-buttons">
                <span
                  class="action-btn collect-btn"
                  @click="collectAllSongs"
                  title="收藏当前队列的所有歌曲"
                  >收藏全部</span
                >
                <span class="action-btn clear-btn" @click="clearCurrentQueue"
                  >清空此列表</span
                >
              </div>
            </div>

            <!-- 歌曲滚动区域 -->
            <div class="songs-scroll-area">
              <el-scrollbar>
                <ul class="song-list" v-if="playerStore.playlist.length > 0">
                  <li
                    v-for="(song, index) in playerStore.playlist"
                    :key="song.id"
                    class="list-item"
                    :class="{ active: song.id === currentSongSafe.id }"
                    @click="playerStore.playSong(song)"
                  >
                   
       <div class="col-icon">
                      <el-icon
                        v-if="song.id === currentSongSafe.id"
                        class="play-icon"
                        ><CaretRight
                      /></el-icon>
                    </div>
                    <div class="col-title">{{ song.title }}</div>
                    <div class="col-artist">
       <template v-if="Array.isArray(song.artistName)">
         <span v-for="(name, idx) in song.artistName" :key="idx">
           <span class="artist-link" @click.stop="toArtistDetail(song.artistId[idx])">{{ name }}</span>
           <span v-if="idx < song.artistName.length - 1"> / </span>
         </span>
       </template>
       <span v-else class="artist-link" @click.stop="toArtistDetail(song.artistId)">
         {{ song.artistName }}
       </span>
    </div>
                    <div class="col-time">
                      {{ formatTime(song.duration || 0) }}
                    </div>
                    <div class="col-action">
                      <el-icon
                        class="del-icon"
                        @click.stop="playerStore.removeSong(index)"
                        ><Close
                      /></el-icon>
                    </div>
                  </li>
                </ul>

                <div class="empty-state" v-else>
                  <p class="empty-text">你还没有添加任何歌曲</p>
                  <div class="empty-links">
                    <span class="link-text">去首页 </span>
                    <router-link
                      to="/home"
                      class="highlight-link"
                      @click="panelVisible = false"
                      >发现音乐</router-link
                    >
                    <span class="link-text">，或在 </span>
                    <router-link
                      to="/my"
                      class="highlight-link"
                      @click="panelVisible = false"
                      >我的音乐</router-link
                    >
                    <span class="link-text"> 收听自己收藏的歌单。</span>
                  </div>
                </div>
              </el-scrollbar>
            </div>
          </div>

          <div class="divider"></div>

          <div class="lyrics-container">
            <el-scrollbar ref="lyricScrollRef">
              <div class="lyric-wrapper" :style="lyricTransformStyle">
                <p v-if="parsedLyrics.length === 0" class="no-lrc">暂无歌词</p>
                <template v-else>
                  <p
                    v-for="(line, index) in parsedLyrics"
                    :key="index"
                    :class="{ current: index === activeLyricIndex }"
                  >
                    {{ line.text }}
                  </p>
                </template>
              </div>
            </el-scrollbar>
          </div>
        </div>
      </div>
    </transition>

    <div class="player-bar-bg"></div>
    <div class="player-bar">
      <!-- 
        锁按钮 (Tab)
      -->
      <div class="lock-wrapper">
        <div 
          class="lock-tab" 
          @click.stop="toggleLock" 
          :title="isLocked ? '已锁定' : '已解锁'"
        >
          <div class="lock-img">
            <el-icon size="14" :color="isLocked ? '#aaa' : '#888'">
              <component :is="isLocked ? Lock : Unlock" />
            </el-icon>
          </div>
        </div>
      </div>

      <!-- 内容包装器 -->
      <div class="content-wrapper">
        
        <!-- 1. 左侧控制按钮 (Prev, Play, Next) -->
        <div class="btns">
          <div class="btn prev" @click="playerStore.prevSong" title="上一首">
            <el-icon><ArrowLeftBold /></el-icon>
          </div>
          <div class="btn play" @click="togglePlay" title="播放/暂停">
            <el-icon size="20" style="margin-left: 2px;">
              <component :is="playerStore.isPlaying ? 'VideoPause' : 'VideoPlay'" />
            </el-icon>
          </div>
          <div class="btn next" @click="playerStore.nextSong" title="下一首">
            <el-icon><ArrowRightBold /></el-icon>
          </div>
        </div>

        <!-- 2. 封面 -->
        <div class="head" @click="toDetail">
          <img 
            :src="currentSongSafe.cover || defaultCoverUrl" 
            class="cover-img"
            @error="e => e.target.src = defaultCoverUrl"
          />
          <div class="mask">
            <el-icon><FullScreen /></el-icon>
          </div>
        </div>

        <!-- 3. 中间信息与进度条 -->
        <div class="play-info">
          <div class="words">
            <span class="title" @click="toDetail" :title="currentSongSafe.title">{{ currentSongSafe.title || '听见好音乐' }}</span>
           <span class="artist-wrapper">
        <template v-if="Array.isArray(currentSongSafe.artistName)">
          <span v-for="(name, idx) in currentSongSafe.artistName" :key="idx">
            <span class="artist link" @click.stop="toArtistDetail(currentSongSafe.artistId[idx])">
              {{ name }}
            </span>
            <span v-if="idx < currentSongSafe.artistName.length - 1" class="divider">/</span>
          </span>
        </template>
        <span v-else class="artist link" @click.stop="toArtistDetail(currentSongSafe.artistId)">
          {{ currentSongSafe.artistName }}
        </span>
      </span>
            <span class="src-icon" title="来源" v-if="currentSongSafe.id"></span>
          </div>
          <div class="play-bar-slider">
            <!-- 进度条 -->
             <div class="m-pbar">
              <el-slider
                v-model="percent"
                class="custom-slider"
                :show-tooltip="false"
                @input="onSliderInput"
                @change="onSliderChange"
              />
            </div>
            <!-- 时间 -->
            <div class="time">
              <em>{{ formatTime(currentTime) }}</em> / {{ formatTime(duration) }}
            </div>
          </div>
        </div>

        <!-- 4. 右侧功能区 -->
        <div class="oper">
          <!-- 这里点击 handleAddToPlaylist 会传递鼠标事件对象 -->
          <el-icon class="icn icn-add" @click="handleAddToPlaylist" title="收藏"><FolderAdd /></el-icon>
          <el-icon class="icn icn-share" title="分享 (未实现)"><Share /></el-icon>
        </div>

        <div class="ctrl">
          <!-- 音量控制 -->
          <el-popover
            placement="top"
            trigger="hover"
            :width="30"
            popper-class="volume-popper"
            :show-arrow="false"
            :offset="10"
          >
            <template #reference>
              <el-icon 
                class="icn icn-vol" 
                @click="toggleMute"
                :style="{ color: volume === 0 ? '#666' : '' }"
              >
                <Headset />
              </el-icon>
            </template>
            <div class="volume-slider-wrapper">
              <el-slider
                v-model="volume"
                vertical
                height="80px"
                :show-tooltip="false"
                @input="onVolumeInput"
                size="small"
              />
            </div>
          </el-popover>

          <el-icon 
            class="icn icn-loop" 
            @click="playerStore.toggleMode" 
            :title="modeTitle"
          >
            <component :is="modeIcon" />
          </el-icon>
          <div class="icn-list" @click="panelVisible = !panelVisible" title="播放列表">
             <el-icon class="icn"><Menu /></el-icon>
             <span class="badge">{{ playerStore.playlist.length }}</span>
          </div>
        </div>

      </div>
    </div>

    <audio
      ref="audioRef"
      :src="currentSongSafe.url"
      @timeupdate="onTimeUpdate"
      @ended="handleEnded"
      @loadedmetadata="onLoadedMetadata"
      @error="handleError"
    ></audio>
  </div>
  <AddToPlaylistDialog ref="addDialogRef" />
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { usePlayerStore } from '@/store/playerStore'
import {
  VideoPlay, VideoPause, ArrowLeftBold, ArrowRightBold, Menu, Refresh, RefreshRight, Switch,
  FullScreen, Close, Delete, CaretRight, FolderAdd, Lock, Unlock, Plus, Share, Headset
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'

import AddToPlaylistDialog from '@/components/AddToPlaylistDialog.vue'
const defaultCoverUrl = new URL('../assets/images/default_cover.png', import.meta.url).href

const addDialogRef = ref(null)

// 自动隐藏 / 锁定 控制
const isLocked = ref(localStorage.getItem('player_locked') === 'true')
const isHidden = ref(false)
const isHovering = ref(false)
let hideTimer = null
const hideDelay = 1500

// --- 音量控制逻辑 ---
const volume = ref(Number(localStorage.getItem('player_volume') || 100))
const lastVolume = ref(100)

// 新增：跳转方法
const toArtistDetail = (id) => {
  // 底部栏可能涉及多歌手数组情况，这里简化处理：
  // 如果是数组取第一个，或者是字符串直接跳转
  let targetId = id
  if (Array.isArray(id) && id.length > 0) {
    targetId = id[0]
  }
  
  if (targetId) {
    router.push(`/artist/${targetId}`)
    panelVisible.value = false // 跳转后关闭播放列表面板
  }
}

const onVolumeInput = (val) => {
  if (audioRef.value) {
    audioRef.value.volume = val / 100
  }
  localStorage.setItem('player_volume', val)
}

const toggleMute = () => {
  if (volume.value > 0) {
    lastVolume.value = volume.value
    volume.value = 0
    onVolumeInput(0)
  } else {
    const target = lastVolume.value > 0 ? lastVolume.value : 100
    volume.value = target
    onVolumeInput(target)
  }
}

const clearHideTimer = () => {
  if (hideTimer) {
    clearTimeout(hideTimer)
    hideTimer = null
  }
}

const startHideTimer = () => {
  clearHideTimer()
  if (isLocked.value) return
  hideTimer = setTimeout(() => {
    if (!panelVisible.value) {
      isHidden.value = true
    }
    hideTimer = null
  }, hideDelay)
}

const onMouseEnter = () => {
  isHovering.value = true
  isHidden.value = false
  clearHideTimer()
}

const onMouseLeave = () => {
  isHovering.value = false
  startHideTimer()
}

const toggleLock = () => {
  isLocked.value = !isLocked.value
  try {
    localStorage.setItem('player_locked', isLocked.value ? 'true' : 'false')
  } catch (e) { }
  if (isLocked.value) {
    isHidden.value = false
    clearHideTimer()
  } else {
    startHideTimer()
  }
}

// 🔥 修复：增加类型判断，避免将 Event 对象传给 Dialog 🔥
const handleAddToPlaylist = (payload) => {
  let ids = []
  
  if (Array.isArray(payload)) {
    // 1. 传入的是数组 (来自收藏全部)
    ids = payload
  } else if (typeof payload === 'number' || (typeof payload === 'string' && payload.length > 0)) {
    // 2. 传入的是单个 ID (来自列表项菜单，如果有的话)
    ids = [payload]
  } else {
    // 3. 传入的是 Event 对象 (点击底部栏收藏图标) 或 null/undefined
    // 此时尝试使用当前播放的歌曲 ID
    if (playerStore.currentSong && playerStore.currentSong.id) {
      ids = [playerStore.currentSong.id]
    }
  }

  // 如果没有有效 ID，提示用户或直接返回
  if (!ids || ids.length === 0) {
    ElMessage.warning('当前没有播放歌曲，无法收藏')
    return
  }
  
  // 打开弹窗
  addDialogRef.value.open(ids)
}

const createNewEmptyQueue = () => {
  ElMessageBox.prompt('请输入新列表名称', '新建列表', {
    confirmButtonText: '创建',
    cancelButtonText: '取消',
    inputPattern: /\S/,
    inputErrorMessage: '列表名不能为空',
  })
    .then(({ value }) => {
      playerStore.createQueueFromPlaylist(value, [])
      ElMessage.success(`列表 ${value} 创建成功`)
    })
    .catch(() => {})
}

const clearCurrentQueue = () => {
  playerStore.clearQueue(playerStore.currentQueueId)
}

const clearAllQueues = () => {
  ElMessageBox.confirm(
    '确定要删除所有队列并恢复到初始状态吗？此操作将删除所有队列并只保留一个默认列表。',
    '确认删除所有队列',
    { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
  )
    .then(() => {
      playerStore.queues = [{ id: 'default', name: '默认列表', songs: [] }]
      playerStore.currentQueueId = 'default'
      playerStore.isPlaying = false
      playerStore.currentSong = null
      ElMessage.success('已恢复到初始播放队列（仅保留默认列表）')
    })
    .catch(() => {})
}

const collectAllSongs = () => {
  const list = playerStore.playlist || []
  if (!list.length) {
    ElMessage.info('当前队列没有歌曲')
    return
  }
  const ids = list.map((s) => s.id)
  handleAddToPlaylist(ids)
}

const router = useRouter()
const playerStore = usePlayerStore()
const audioRef = ref(null)
const panelVisible = ref(false)
const panelRef = ref(null)

const currentSongSafe = computed(
  () =>
    playerStore.currentSong || {
      id: '',
      title: '',
      artistName: '',
      cover: '',
      url: '',
      duration: 0,
      lyrics: '',
    }
)

const currentTime = ref(0)
const duration = ref(0)
const percent = ref(0)
const isDragging = ref(false)

const parsedLyrics = ref([])
const activeLyricIndex = ref(0)
const lyricScrollRef = ref(null)

const lyricTransformStyle = computed(() => {
  const offset = 110 - activeLyricIndex.value * 30
  return { transform: `translateY(${offset}px)` }
})

const handleClickOutside = (e) => {
  if (
    panelVisible.value &&
    panelRef.value &&
    !panelRef.value.contains(e.target) &&
    !e.target.closest('.bottom-player')
  ) {
    panelVisible.value = false
    if (!isHovering.value) startHideTimer()
  }
}
onMounted(() => {
  document.addEventListener('click', handleClickOutside)
  if (playerStore.currentSong && audioRef.value) audioRef.value.currentTime = 0
  if (!isLocked.value) startHideTimer()
  if(audioRef.value) audioRef.value.volume = volume.value / 100
})
onUnmounted(() => {
  document.removeEventListener('click', handleClickOutside)
  clearHideTimer()
})

watch(
  () => playerStore.currentSong,
  async (newSong) => {
    if (newSong) {
      parseLrc(newSong.lyrics)
      await nextTick()
      if (audioRef.value && playerStore.isPlaying) {
        audioRef.value.play().catch(() => {})
      }
    }
  },
  { deep: true }
)

watch(() => playerStore.isPlaying, (val) => {
  if (!audioRef.value) return
  val ? audioRef.value.play() : audioRef.value.pause()
})

watch(panelVisible, (val) => {
  if (val) {
    isHidden.value = false
    clearHideTimer()
  } else if (!isHovering.value) {
    startHideTimer()
  }
})

const onTimeUpdate = (e) => {
  const time = e.target.currentTime
  currentTime.value = time
  playerStore.currentTime = time
  if (!isDragging.value && duration.value > 0) {
    percent.value = (time / duration.value) * 100
  }
  syncLyrics(time)
}

const onSliderInput = () => {
  isDragging.value = true
}
const onSliderChange = (val) => {
  const newTime = (val / 100) * duration.value
  audioRef.value.currentTime = newTime
  isDragging.value = false
}

const onLoadedMetadata = (e) => {
  duration.value = e.target.duration
  playerStore.duration = e.target.duration
  e.target.volume = volume.value / 100
}

const handleEnded = () => {
  if (playerStore.playMode === 1) {
    audioRef.value.currentTime = 0
    audioRef.value.play()
  } else {
    playerStore.nextSong()
  }
}

const handleError = () => {
  playerStore.isPlaying = false
}

const parseLrc = (lrc) => {
  parsedLyrics.value = []
  activeLyricIndex.value = 0
  if (!lrc) return
  const lines = lrc.split('\n')
  const timeReg = /\[(\d{2}):(\d{2})\.(\d{2,3})\]/
  lines.forEach((line) => {
    const match = timeReg.exec(line)
    if (match && line.replace(timeReg, '').trim()) {
      const t =
        parseInt(match[1]) * 60 + parseInt(match[2]) + parseInt(match[3]) / 1000
      parsedLyrics.value.push({
        time: t,
        text: line.replace(timeReg, '').trim(),
      })
    }
  })
}

const syncLyrics = (time) => {
  if (!parsedLyrics.value.length) return
  const idx = parsedLyrics.value.findIndex((item, i) => {
    const next = parsedLyrics.value[i + 1]
    return time >= item.time && (!next || time < next.time)
  })
  if (idx !== -1 && idx !== activeLyricIndex.value) {
    activeLyricIndex.value = idx
  }
}

const togglePlay = () => playerStore.togglePlay()

const toDetail = () => {
  panelVisible.value = false
  if (playerStore.currentSong && playerStore.currentSong.id) {
    router.push(`/song/${playerStore.currentSong.id}`)
  }
}
const getArtistName = (name) => {
  if (!name) return ''
  return Array.isArray(name) ? name.join('/') : name
}
const formatTime = (t) => {
  if (!t) return '00:00'
  const m = Math.floor(t / 60)
    .toString()
    .padStart(2, '0')
  const s = Math.floor(t % 60)
    .toString()
    .padStart(2, '0')
  return `${m}:${s}`
}
const modeIcon = computed(
  () => [Refresh, RefreshRight, Switch][playerStore.playMode]
)
const modeTitle = computed(
  () => ['列表循环', '单曲循环', '随机播放'][playerStore.playMode]
)

onMounted(() => {
  if (playerStore.currentSong && audioRef.value) audioRef.value.currentTime = 0
  if (!isLocked.value) startHideTimer()
})
</script>

<style scoped>
.bottom-player {
  position: fixed;
  bottom: 0;
  left: 0;
  width: 100%;
  height: 53px;
  z-index: 9999;
}
.bottom-player .player-bar,
.bottom-player .player-bar-bg {
  transition: transform 0.4s cubic-bezier(0.2, 0.8, 0.2, 1);
}
.bottom-player.hidden .player-bar,
.bottom-player.hidden .player-bar-bg {
  transform: translateY(52px);
}
.player-bar-bg {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 53px;
  background-color: #212124;
  box-shadow: 0 -1px 0 rgba(255, 255, 255, 0.05);
}
.player-bar {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 53px;
  z-index: 10000;
}
.lock-wrapper {
  position: absolute;
  top: -14px;
  right: 0;
  left: 0;
  margin: 0 auto;
  width: 90%;
  height: 20px;
  pointer-events: none;
  z-index: 10001;
}
.lock-tab {
  pointer-events: auto;
  position: absolute;
  top: 0;
  right: 15px;
  width: 52px;
  height: 20px;
  background-color: #212124;
  border-radius: 6px 6px 0 0;
  cursor: pointer;
  box-shadow: 0 -3px 5px rgba(0, 0, 0, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.2s;
}
.lock-tab:hover {
  background-color: #2a2a2a;
}
.content-wrapper {
  position: relative;
  width: 980px;
  height: 100%;
  margin: 0 auto;
  display: flex;
  align-items: center;
}
.btns {
  width: 137px;
  display: flex;
  align-items: center;
  padding-left: 10px;
}
.btn {
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  margin-right: 8px;
  color: #ccc;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  border: 1px solid transparent;
  transition: all 0.2s;
}
.btn:hover {
  color: #fff;
  text-shadow: 0 0 5px rgba(255,255,255,0.3);
}
.btn.prev, .btn.next {
  border: 1px solid #555;
}
.btn.prev:hover, .btn.next:hover {
  border-color: #fff;
}
.btn.play {
  width: 36px;
  height: 36px;
  color: #fff;
  border: 1px solid #fff;
  background: rgba(0,0,0,0.1);
}
.btn.play:hover {
  background: rgba(255,255,255,0.1);
  box-shadow: 0 0 5px rgba(255,255,255,0.2);
}
.head {
  position: relative;
  width: 34px;
  height: 34px;
  margin: 6px 15px 0 0;
  cursor: pointer;
  border-radius: 4px;
  overflow: hidden;
  box-shadow: 0 0 2px rgba(0,0,0,0.5);
  flex-shrink: 0;
}
.cover-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.mask {
  position: absolute;
  top: 0; left: 0; width: 100%; height: 100%;
  background: rgba(0,0,0,0.4);
  display: none;
  align-items: center;
  justify-content: center;
  color: #fff;
}
.head:hover .mask { display: flex; }
.play-info {
  flex: 1;
  height: 53px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.words {
  height: 20px;
  line-height: 20px;
  overflow: hidden;
  display: flex;
  align-items: center;
  font-size: 12px;
  margin-bottom: 2px;
}
.title {
  color: #e8e8e8;
  margin-right: 10px;
  cursor: pointer;
}
.title:hover { text-decoration: underline; }
.artist {
  color: #9b9b9b;
  margin-right: 10px;
}
.artist:hover { text-decoration: underline; }
.play-bar-slider {
  display: flex;
  align-items: center;
  width: 466px;
}
.m-pbar {
  flex: 1;
  position: relative;
  height: 9px;
  margin-right: 10px;
}
.m-pbar :deep(.el-slider) {
  height: 9px;
}
.m-pbar :deep(.el-slider__runway) {
  height: 9px;
  margin: 0;
  background-color: #1a1a1a;
  border-radius: 4.5px;
  border-bottom: 1px solid #333;
  box-shadow: inset 0 1px 2px rgba(0,0,0,0.5);
}
.m-pbar :deep(.el-slider__bar) {
  height: 9px;
  background-color: #c20c0c;
  border-radius: 4.5px;
}
.m-pbar :deep(.el-slider__button) {
  width: 14px;
  height: 14px;
  border: 1px solid #fff;
  background-color: #fff;
  box-shadow: 0 0 2px rgba(0,0,0,0.3);
}
.m-pbar :deep(.el-slider__button-wrapper) {
  top: -12px;
}
.time {
  color: #797979;
  font-size: 11px;
}
.time em {
  color: #a1a1a1;
  font-style: normal;
}
.oper {
  width: 60px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  margin-left: 20px;
}
.icn {
  cursor: pointer;
  color: #888;
  margin: 0 5px;
  font-size: 18px;
}
.icn:hover { color: #fff; }
.ctrl {
  position: relative;
  z-index: 10;
  width: 113px;
  padding-left: 13px;
  background: url('') no-repeat -147px -238px;
  display: flex;
  align-items: center;
}
.icn-vol { margin-right: 10px; }
.icn-loop { margin-right: 10px; }
.icn-list {
  display: flex;
  align-items: center;
  width: 50px;
  padding-left: 10px;
  cursor: pointer;
  color: #888;
}
.icn-list:hover { color: #fff; }
.badge {
  font-size: 10px;
  margin-left: 4px;
  background: #1a1a1a;
  padding: 0 6px;
  border-radius: 8px;
  color: #666;
}
.playlist-panel {
  position: fixed;
  bottom: 48px;
  left: 50%;
  transform: translateX(-50%);
  width: 980px;
  height: 300px;
  background: #2a2a2a;
  border-radius: 8px 8px 0 0;
  box-shadow: 0 -4px 20px rgba(0, 0, 0, 0.5);
  display: flex;
  flex-direction: column;
  z-index: 9998;
  color: #ccc;
  font-size: 12px;
}
.panel-header {
  height: 40px;
  background: #1f1f1f;
  display: flex;
  border-radius: 8px 8px 0 0;
  border-bottom: 1px solid #000;
}
.header-left {
  width: 55%;
  padding: 0 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-right: 1px solid #000;
}
.header-right {
  width: 45%;
  padding: 0 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.header-actions span {
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 4px;
}
.header-actions span:hover {
  color: #fff;
}
.close-btn {
  cursor: pointer;
  font-size: 16px;
}
.close-btn:hover {
  color: #fff;
}
h3 {
  margin: 0;
  font-size: 14px;
  color: #e2e2e2;
}
.panel-body {
  flex: 1;
  display: flex;
  overflow: hidden;
}
.list-container {
  width: 55%;
  background: #2a2a2a;
  border-right: 1px solid #000;
  position: relative;
  display: flex;
  flex-direction: column;
}
.song-list {
  padding: 0;
  margin: 0;
  list-style: none;
}
.list-item {
  display: flex;
  height: 28px;
  line-height: 28px;
  padding: 0 20px;
  cursor: pointer;
  transition: background 0.1s;
}
.list-item:hover {
  background: rgba(0, 0, 0, 0.3);
  color: #fff;
}
.list-item.active {
  background: rgba(0, 0, 0, 0.3);
  color: #fff;
}
.list-item.active .col-title,
.list-item.active .col-artist {
  color: #fff;
}
.col-icon {
  width: 20px;
  color: #c20c0c;
  display: flex;
  align-items: center;
}
.col-title {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.col-artist {
  width: 120px;
  color: #666;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.list-item:hover .col-artist {
  color: #fff;
}
.col-time {
  width: 50px;
  color: #666;
  text-align: right;
}
.col-action {
  width: 30px;
  text-align: right;
}
.del-icon {
  display: none;
}
.list-item:hover .del-icon {
  display: inline-block;
}
.lyrics-container {
  width: 45%;
  background: #2e3030;
  position: relative;
  overflow: hidden;
  mask-image: linear-gradient(
    to bottom,
    transparent,
    black 15%,
    black 85%,
    transparent
  );
}
.lyric-wrapper {
  width: 100%;
  text-align: center;
  transition: transform 0.3s ease-out;
  padding: 20px 0;
}
.lyric-wrapper p {
  height: 30px;
  line-height: 30px;
  color: #989898;
  transition: color 0.3s;
  margin: 0;
}
.lyric-wrapper p.current {
  color: #fff;
  font-size: 14px;
  font-weight: bold;
}
.no-lrc {
  margin-top: 100px;
  color: #666;
}
.slide-fade-enter-active,
.slide-fade-leave-active {
  transition: all 0.3s ease;
}
.slide-fade-enter-from,
.slide-fade-leave-to {
  transform: translateY(20px);
  opacity: 0;
}
.empty-state {
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #888;
  padding-top: 60px;
}
.empty-text {
  font-size: 14px;
  margin-bottom: 10px;
  color: #ccc;
}
.empty-links {
  font-size: 13px;
  color: #666;
}
.highlight-link {
  color: #fff;
  text-decoration: underline;
  cursor: pointer;
  margin: 0 4px;
}
.highlight-link:hover {
  color: #ec4141;
}
.queue-tabs {
  border-bottom: 1px solid #333;
  margin-bottom: 8px;
  padding: 0 8px;
}
.tab-wrapper {
  display: flex;
  gap: 8px;
  padding: 8px 0;
  white-space: nowrap;
}
.queue-tab {
  flex: 0 0 auto;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  background: rgba(255, 255, 255, 0.05);
  border-radius: 16px;
  cursor: pointer;
  transition: all 0.3s;
  font-size: 12px;
  white-space: nowrap;
}
.queue-tab:hover {
  background: rgba(255, 255, 255, 0.15);
}
.queue-tab.active {
  background: rgba(194, 12, 12, 0.3);
  border: 1px solid rgba(194, 12, 12, 0.6);
  color: #fff;
}
.tab-name {
  max-width: 80px;
  overflow: hidden;
  text-overflow: ellipsis;
}
.tab-count {
  font-size: 11px;
  color: #999;
  background: rgba(255, 255, 255, 0.1);
  padding: 2px 6px;
  border-radius: 10px;
}
.queue-tab.active .tab-count {
  background: rgba(194, 12, 12, 0.4);
  color: #fff;
}
.tab-close {
  width: 12px;
  height: 12px;
  cursor: pointer;
  margin-left: 4px;
  opacity: 0;
  transition: opacity 0.2s;
}
.queue-tab:hover .tab-close {
  opacity: 1;
}
.queue-tab.add-btn {
  padding: 6px 8px;
  background: rgba(194, 12, 12, 0.2);
  border: 1px dashed rgba(194, 12, 12, 0.4);
  justify-content: center;
}
.queue-tab.add-btn:hover {
  background: rgba(194, 12, 12, 0.3);
  border-color: rgba(194, 12, 12, 0.6);
}
.list-action-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 12px;
  border-bottom: 1px solid #333;
  margin-bottom: 8px;
  font-size: 12px;
}
.info-text {
  color: #999;
}
.clear-btn {
  color: #c20c0c;
  cursor: pointer;
  transition: color 0.2s;
}
.clear-btn:hover {
  color: #ff0000;
  text-decoration: underline;
}
.action-buttons {
  display: inline-flex;
  gap: 10px;
  align-items: center;
}
.action-btn {
  cursor: pointer;
  color: #999;
  padding: 4px 8px;
  border-radius: 4px;
  transition: background 0.15s, color 0.15s;
}
.action-btn:hover {
  color: #fff;
  background: rgba(255, 255, 255, 0.03);
}
.collect-btn {
  color: #f3b33a;
}
.collect-btn:hover {
  color: #ffda6a;
}
.songs-scroll-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.songs-scroll-area .el-scrollbar {
  height: 100%;
}
.song-list {
  list-style: none;
  padding: 0;
  margin: 0;
}
</style>

<style>
.volume-popper.el-popover {
  background: #2a2a2a !important;
  border: 1px solid #1f1f1f !important;
  padding: 10px 0 !important;
  min-width: 32px !important;
  box-shadow: 0 2px 10px rgba(0,0,0,0.5) !important;
  z-index: 11000 !important; /* 提升到播放面板之上 */
}
.volume-slider-wrapper {
  height: 80px;
  display: flex;
  justify-content: center;

}
.volume-slider-wrapper .el-slider__runway {
  background-color: #111;
}
.volume-slider-wrapper .el-slider__bar {
  background-color: #c20c0c;
}
.volume-slider-wrapper .el-slider__button {
  width: 12px;
  height: 12px;
  border: none;
}

/* 新增样式：让底部栏歌手名有手型 */
.artist.link-cursor {
  cursor: pointer;
}
.artist.link-cursor:hover {
  text-decoration: underline;
  color: #fff; /* hover时高亮 */
}

/* 列表中的歌手名 hover 效果 */
.col-artist span {
  cursor: pointer;
}
.col-artist span:hover {
  text-decoration: underline;
  color: #fff;
}

/* 补充样式 */
.artist-link {
  cursor: pointer;
}
.artist-link:hover {
  text-decoration: underline;
  color: #fff;
}

.artist-wrapper {
  margin-right: 10px;
  color: #9b9b9b;
  font-size: 12px;
}
.artist.link {
  cursor: pointer;
  color: #9b9b9b; /* 保持原有颜色 */
}
.artist.link:hover {
  text-decoration: underline;
  color: #fff;
}
.divider {
  margin: 0 2px;
}
</style>