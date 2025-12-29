<template>
  <div class="toplist-container">
    <!-- 左侧榜单导航 -->
    <div class="aside">
      <div class="aside-section">
        <h3 class="section-title">官方榜</h3>
        <ul class="rank-nav">
          <li
            v-for="r in featureRanks"
            :key="r.type"
            :class="{ active: currentType === r.type }"
            @click="switchRank(r.type)"
          >
            <div class="rank-cover">
              <img :src="r.cover || 'default_rank.png'" />
            </div>
            <div class="rank-info">
              <p class="rank-name">{{ r.name }}</p>
              <p class="rank-update">{{ r.updateFrequency }}</p>
            </div>
          </li>
        </ul>
      </div>
    </div>

    <!-- 右侧详情内容 -->
    <div class="main-content" v-loading="loading">
      <div class="rank-detail">
        <!-- 1. 头部信息 -->
        <div class="detail-header">
          <div class="cover-wrap">
            <img
              :src="currentRankInfo.cover || 'default_cover.png'"
              class="cover-img"
            />
            <div class="cover-mask"></div>
          </div>

          <div class="info-wrap">
            <div class="title-row">
              <h2 class="rank-title">{{ currentRankInfo.name }}</h2>
            </div>

            <div class="update-info">
              <el-icon><Timer /></el-icon>
              <span class="update-text">最近更新：{{ currentDate }}</span>
              <span class="freq-text"
                >（{{ currentRankInfo.updateFrequency }}）</span
              >
            </div>

            <div class="actions-row">
              <el-button-group class="play-btn-group">
                <el-button type="primary" @click="playAll">
                  <el-icon><VideoPlay /></el-icon> 播放全部
                </el-button>
                <el-button
                  type="primary"
                  class="add-to-queue-btn"
                  @click="addAllToQueue"
                >
                  <el-icon><Plus /></el-icon>
                </el-button>
              </el-button-group>
              <el-button @click="collectPlaylist"
                ><el-icon><FolderAdd /></el-icon> 收藏</el-button
              >
              <el-button
                ><el-icon><Share /></el-icon> 分享</el-button
              >
              <el-button
                ><el-icon><Download /></el-icon> 下载</el-button
              >
              <el-button @click="scrollToComments"
                ><el-icon><ChatLineRound /></el-icon> 评论</el-button
              >
            </div>
          </div>
        </div>

        <!-- 2. 歌曲列表 -->
        <div class="song-table-wrapper">
          <div class="table-header">
            <h3>
              歌曲列表 <span class="sub-text">{{ songs.length }}首歌</span>
            </h3>
            <div class="play-count">
              {{ currentType === 'rise' ? '今日增量：' : '累计播放：' }}
              <span class="red">{{ formatPlayCount(rankTotalCount) }}</span
              >次
            </div>
          </div>

          <el-table
            :data="songs"
            stripe
            class="music-table"
            @row-dblclick="playOne"
          >
            <el-table-column type="index" width="50" align="center">
              <template #default="scope">
                <span
                  class="index-num"
                  :class="{ 'top-three': scope.$index < 3 }"
                >
                  {{ scope.$index + 1 }}
                </span>
              </template>
            </el-table-column>

            <!-- 标题列 -->
            <el-table-column prop="title" label="歌曲标题" min-width="200">
              <template #default="{ row }">
                <div class="title-cell">
                  <span
                    class="song-title link-text"
                    @click.stop="toSongDetail(row.id)"
                  >
                    {{ row.title }}
                  </span>
                  <span v-if="row.alias" class="song-alias"
                    >({{ row.alias }})</span
                  >
                </div>
              </template>
            </el-table-column>

            <!-- 时长列 (含悬浮操作) -->
            <el-table-column prop="duration" label="时长" width="150">
              <template #default="{ row }">
                <div class="duration-cell">
                  <span class="duration-text">{{
                    formatDuration(row.duration)
                  }}</span>
                  <div class="hover-actions">
                    <el-tooltip content="播放" placement="top">
                      <el-icon class="act-btn" @click.stop="playOne(row)"
                        ><VideoPlay
                      /></el-icon>
                    </el-tooltip>
                    <el-tooltip content="下一首播放" placement="top">
                      <el-icon class="act-btn" @click.stop="addToQueue(row)"
                        ><Plus
                      /></el-icon>
                    </el-tooltip>
                    <el-tooltip content="收藏" placement="top">
                      <el-icon class="act-btn" @click.stop="collectSong(row)"
                        ><FolderAdd
                      /></el-icon>
                    </el-tooltip>
                    <el-tooltip content="下载" placement="top">
                      <el-icon class="act-btn"><Download /></el-icon>
                    </el-tooltip>
                  </div>
                </div>
              </template>
            </el-table-column>

            <!-- 歌手列 -->
            <el-table-column
              prop="artistName"
              label="歌手"
              width="180"
              show-overflow-tooltip
            >
              <template #default="{ row }">
                <template v-if="Array.isArray(row.artistName)">
                  <span v-for="(name, index) in row.artistName" :key="index">
                    <span
                      class="link-text"
                      @click.stop="toArtistDetail(row.artistId[index])"
                    >
                      {{ name }}
                    </span>
                    <span v-if="index < row.artistName.length - 1"> / </span>
                  </span>
                </template>
                <span
                  v-else
                  class="link-text"
                  @click.stop="toArtistDetail(row.artistId)"
                >
                  {{ getArtistName(row.artistName) }}
                </span>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <!-- 3. 评论区 -->
        <div id="comment-section">
          <!-- 使用榜单类型作为ID来区分评论区，或者后端有专门的rankId -->
          <!-- <CommentSection :id="'rank_' + currentType" /> -->
          <CommentSection
            v-if="currentType"
            :key="currentType"
            type="RANK"
            :targetId="currentType"
          />
        </div>
      </div>
    </div>

    <!-- 弹窗组件 -->
    <AddToPlaylistDialog ref="addDialogRef" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import {
  Timer,
  VideoPlay,
  Plus,
  ChatLineRound,
  Share,
  Download,
  FolderAdd,
} from '@element-plus/icons-vue'
import { usePlayerStore } from '@/store/playerStore'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'
import CommentSection from '@/components/CommentSection.vue'
import AddToPlaylistDialog from '@/components/AddToPlaylistDialog.vue'

const router = useRouter()
const playerStore = usePlayerStore()
const loading = ref(false)
const currentType = ref('hot')
const songs = ref([])
const addDialogRef = ref(null)

// 榜单配置 (实际开发中这些配置也可以从后端获取)
const featureRanks = [
  {
    type: 'hot',
    name: '热歌榜',
    desc: '全站最热歌曲',
    cover:
      'https://p1.music.126.net/GhhuF6Ep5Tq9IEvLsyCN7w==/18708190348493329.jpg',
    updateFrequency: '每日更新',
  },
  {
    type: 'new',
    name: '新歌榜',
    desc: '最新发行单曲',
    cover:
      'https://p1.music.126.net/N2HO5j8f9yZi9rycsjH3oA==/18713687906568048.jpg',
    updateFrequency: '每日更新',
  },
  {
    type: 'rise',
    name: '飙升榜',
    desc: '人气飞速上升',
    cover:
      'https://p1.music.126.net/DrRIg6CrgDfVLEph9SNh7w==/18696095720518497.jpg',
    updateFrequency: '每日更新',
  },
  {
    type: 'original',
    name: '原创榜',
    desc: '独立音乐人作品',
    cover:
      'https://p1.music.126.net/sBzD11nforcuh1jdLSgX7g==/18740076185638788.jpg',
    updateFrequency: '每日更新',
  },
]

const currentRankInfo = computed(
  () =>
    featureRanks.find((r) => r.type === currentType.value) || featureRanks[0]
)
const currentDate = new Date().toLocaleDateString('zh-CN', {
  month: '2-digit',
  day: '2-digit',
})
const rankTotalCount = ref(0) // 定义响应式变量

// 加载榜单数据
const loadRankData = async () => {
  loading.value = true
  try {
    const res = await request.get('/api/client/song/rank', {
      params: { type: currentType.value },
    })
    if (res.code === 200) {
      // 这里的 res.data 变成了我们封装的 VO 对象
      songs.value = res.data.songs || []
      rankTotalCount.value = res.data.totalPlayCount || 0
    }
  } catch (e) {
    ElMessage.error('获取榜单数据失败')
  } finally {
    loading.value = false
  }
}

// 数值格式化函数：将 120000 转化为 12万
const formatPlayCount = (num) => {
  if (num >= 100000000) {
    return (num / 100000000).toFixed(1) + '亿'
  } else if (num >= 10000) {
    return (num / 10000).toFixed(1) + '万'
  }
  return num
}

// 切换榜单
const switchRank = (type) => {
  if (currentType.value === type) return
  currentType.value = type
  songs.value = [] // 清空旧数据防止闪烁
  loadRankData()
}

// 播放全部
const playAll = () => {
  if (songs.value.length === 0) return
  playerStore.createQueueFromPlaylist(currentRankInfo.value.name, songs.value)
  ElMessage.success('开始播放榜单')
}

const addAllToQueue = () => {
  songs.value.forEach((s) => playerStore.addToQueue(s))
  ElMessage.success('已添加到播放列表')
}

// 单曲操作
const playOne = (song) => {
  playerStore.addToQueue(song)
  playerStore.playSong(song)
}

const addToQueue = (song) => {
  playerStore.addToQueue(song)
  ElMessage.success('已加入播放列表')
}

const collectSong = (song) => {
  addDialogRef.value.open([song.id])
}

const collectPlaylist = () => {
  // 收藏整个榜单其实就是收藏榜单里的所有歌
  const ids = songs.value.map((s) => s.id)
  if (ids.length > 0) {
    addDialogRef.value.open(ids)
  } else {
    ElMessage.warning('榜单为空')
  }
}

// 跳转
const toSongDetail = (id) => router.push(`/song/${id}`)
const toArtistDetail = (id) => {
  if (id) router.push(`/artist/${id}`)
}

// 辅助函数
const formatDuration = (s) => {
  const m = Math.floor(s / 60)
    .toString()
    .padStart(2, '0')
  const sec = (s % 60).toString().padStart(2, '0')
  return `${m}:${sec}`
}
const getArtistName = (name) => (Array.isArray(name) ? name.join(' / ') : name)

const scrollToComments = () => {
  document
    .getElementById('comment-section')
    ?.scrollIntoView({ behavior: 'smooth' })
}

onMounted(loadRankData)
</script>

<style scoped>
.toplist-container {
  display: flex;
  max-width: 980px;
  margin: 0 auto;
  background: #fff;
  border: 1px solid #d3d3d3;
  min-height: calc(100vh - 142px);
}

.play-btn-group {
  display: inline-flex;
  white-space: nowrap;
  vertical-align: middle;
}

/* --- 左侧侧边栏 --- */
.aside {
  width: 240px;
  background: #f9f9f9;
  border-right: 1px solid #d3d3d3;
  padding-bottom: 40px;
}

.section-title {
  padding: 20px 10px 10px 15px;
  font-size: 14px;
  font-family: simsun, \5b8b\4f53; /* 宋体风格，仿网易 */
  color: #000;
}

.rank-nav {
  list-style: none;
  padding: 0;
  margin: 0;
}

.rank-nav li {
  display: flex;
  padding: 12px 20px; /* 稍微增加内边距 */
  cursor: pointer;
  align-items: center; /* 垂直居中 */
}
.rank-nav li:hover {
  background-color: #f4f2f2;
}

.rank-nav li.active {
  background-color: #e6e6e6;
}

.rank-cover {
  position: relative;
  width: 40px;
  height: 40px;
  margin-right: 10px;
}

.rank-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.rank-info {
  display: flex;
  flex-direction: column;
  justify-content: center;
  margin-left: 10px; /* 确保文字离图片有间距 */
}

.rank-name {
  font-size: 13px;
  color: #333;
  margin-bottom: auto;
}

.rank-desc,
.rank-update {
  /* 兼容旧样式名 */
  font-size: 12px;
  color: #999;
  margin-top: auto;
}

/* --- 右侧内容区 --- */
.main-content {
  flex: 1;
  padding: 40px;
  background: #fff;
}

.detail-header {
  display: flex;
  margin-bottom: 30px;
}

.cover-wrap {
  width: 150px;
  height: 150px;
  padding: 3px;
  border: 1px solid #ccc;
  margin-right: 30px;
  position: relative;
}

.cover-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.info-wrap {
  flex: 1;
}

.rank-title {
  font-size: 20px;
  font-weight: normal;
  margin-bottom: 10px;
  color: #333;
}

.update-info {
  margin-bottom: 20px;
  color: #666;
  font-size: 12px;
  display: flex;
  align-items: center;
  gap: 5px;
}

.freq-text {
  color: #999;
}

.actions-row {
  display: flex;
  gap: 10px;
}

/* --- 歌曲列表样式 (复用 PlaylistDetail 风格) --- */
.table-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  border-bottom: 2px solid #c20c0c;
  padding-bottom: 5px;
  margin-bottom: 0; /* el-table 顶部有空隙 */
}

.table-header h3 {
  font-size: 20px;
  font-weight: normal;
  color: #333;
}

.sub-text {
  font-size: 12px;
  color: #666;
  margin-left: 20px;
}

.play-count {
  font-size: 12px;
  color: #666;
}

.red {
  color: #c20c0c;
  font-weight: bold;
}

.music-table {
  font-size: 12px;
}

.index-num {
  color: #999;
  font-size: 12px;
}
/* 前三名高亮 */
.index-num.top-three {
  color: #c20c0c;
  font-weight: bold;
}

.title-cell {
  display: flex;
  align-items: center;
  overflow: hidden;
}

.song-title {
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.song-alias {
  color: #aeaeae;
  margin-left: 5px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.link-text {
  cursor: pointer;
}
.link-text:hover {
  text-decoration: underline;
  color: #333;
}

/* 时长列与悬浮操作 */
.duration-cell {
  position: relative;
  display: flex;
  align-items: center;
  height: 24px;
}

.hover-actions {
  display: none;
  align-items: center;
}

/* 核心：悬浮行显示操作 */
:deep(.el-table__row:hover) .duration-text {
  display: none;
}

:deep(.el-table__row:hover) .hover-actions {
  display: flex;
}

.act-btn {
  font-size: 16px;
  margin-right: 6px;
  cursor: pointer;
  color: #999;
}
.act-btn:hover {
  color: #666;
}

/* 评论区 */
#comment-section {
  margin-top: 40px;
}
</style>
