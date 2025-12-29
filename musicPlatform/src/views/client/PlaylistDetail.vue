<template>
  <div class="playlist-detail-page" v-loading="loading">
    <div v-if="playlist" class="content-container">
      <!-- 头部信息 -->
      <div class="detail-header">
        <div class="cover-wrap">
          <img :src="playlist.cover || 'default_cover.png'" class="cover-img" />
        </div>

        <div class="info-wrap">
          <div class="title-row">
            <el-tag type="danger" effect="dark" class="tag">歌单</el-tag>
            <h2>{{ playlist.title }}</h2>
          </div>

          <div class="creator-row">
            <el-avatar :size="30" src="user_avatar.png" />
            <span class="nickname">{{
              playlist.userName || '用户' + playlist.userId
            }}</span>
            <span class="create-time"
              >{{ formatTime(playlist.createTime) }} 创建</span
            >
          </div>

          <div class="actions-row">
            <el-button-group>
              <el-button type="primary" @click="playAll">
                <el-icon><VideoPlay /></el-icon> 播放
              </el-button>
              <el-button
                type="primary"
                class="add-to-queue-btn"
                @click="addAllToCurrent"
              >
                <el-icon><Plus /></el-icon>
              </el-button>
            </el-button-group>
            <!-- <el-button @click="collectPlaylist"><el-icon><FolderAdd /></el-icon> 收藏</el-button> -->

            <el-button
              v-if="playlist.userId !== userStore.userInfo.id"
              :type="isCollected ? 'success' : 'default'"
              :icon="isCollected ? 'CircleCheckFilled' : 'Star'"
              @click="handleCollect"
            >
              {{ isCollected ? '已收藏' : '收藏' }}
            </el-button>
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

          <div class="desc-row" v-if="displayTags.length > 0">
            标签：
            <span v-for="tag in displayTags" :key="tag" class="tag-text">
              {{ tag }}
            </span>
          </div>
          <div class="desc-row description" v-if="playlist.description">
            介绍：{{ playlist.description }}
          </div>
        </div>
      </div>

      <!-- 歌曲列表 -->
      <div class="song-table-wrapper">
        <div class="table-header">
          <h3>
            歌曲列表 <span class="sub-text">{{ songList.length }}首歌</span>
          </h3>
          <div class="play-count">
            播放：<span class="red">{{ playlist.playCount || 0 }}</span
            >次
          </div>
        </div>

        <el-table
          :data="songList"
          stripe
          class="music-table"
          @row-dblclick="playOne"
        >
          <el-table-column type="index" width="50" align="center">
            <template #default="scope">
              <span class="index-num">{{ scope.$index + 1 }}</span>
            </template>
          </el-table-column>

          <el-table-column prop="title" label="歌曲标题" min-width="200">
            <template #default="{ row }">
              <span
                class="song-title link-text"
                @click.stop="toSongDetail(row.id)"
                >{{ row.title }}</span
              >
            </template>
          </el-table-column>

          <!-- 时长列：包含悬浮操作 (替换了原来的操作列) -->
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
                  <!-- 广场歌单通常是只读的，删除按钮可能不适用，但为了保持一致性可以保留或者移除 -->
                  <!-- 这里保留删除按钮，但逻辑可能是从当前播放列表删除或者不做操作，视需求而定。 -->
                  <!-- 如果是用户自己的歌单详情页复用此组件，删除是有意义的。如果是广场歌单，通常用户不能删除里面的歌。 -->
                  <!-- 假设这是只读视图，我们可以隐藏删除按钮，或者仅允许管理员操作。这里暂时保留但提示不可用或用于其他逻辑 -->
                  <!-- <el-tooltip content="删除" placement="top">
                    <el-icon class="act-btn" @click.stop="removeSong(row)"><Delete /></el-icon>
                  </el-tooltip> -->
                </div>
              </div>
            </template>
          </el-table-column>

          <el-table-column
            prop="artistName"
            label="歌手"
            width="150"
            show-overflow-tooltip
          >
            <template #default="{ row }">
              <template v-if="Array.isArray(row.artistName)">
                <span v-for="(name, index) in row.artistName" :key="index">
                  <span
                    class="link-text"
                    @click.stop="
                      toArtistDetail(
                        Array.isArray(row.artistId)
                          ? row.artistId[index]
                          : row.artistId
                      )
                    "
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
                {{ row.artistName }}
              </span>
            </template>
          </el-table-column>

          <el-table-column
            prop="albumName"
            label="专辑"
            width="180"
            show-overflow-tooltip
          >
            <template #default="{ row }">
              <template v-if="Array.isArray(row.albumName)">
                <span v-for="(name, index) in row.albumName" :key="index">
                  <span
                    class="link-text"
                    @click.stop="
                      toAlbumDetail(
                        Array.isArray(row.albumId)
                          ? row.albumId[index]
                          : row.albumId
                      )
                    "
                  >
                    {{ name }}
                  </span>
                  <span v-if="index < row.albumName.length - 1"> / </span>
                </span>
              </template>

              <span
                v-else
                class="link-text"
                @click.stop="toAlbumDetail(row.albumId)"
              >
                {{ row.albumName }}
              </span>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <!-- 评论区 -->
      <CommentSection
        v-if="playlist.id"
        type="PLAYLIST"
        :targetId="playlist.id"
      />
    </div>
  </div>
  <AddToPlaylistDialog ref="addDialogRef" />
</template>

<script setup>
import { ref, onMounted, watch, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { usePlayerStore } from '@/store/playerStore'
import {
  getPlaylistDetail,
  incrementPlaylistView,
  collectPlaylist,
} from '@/api/modules/client'
import {
  VideoPlay,
  Plus,
  FolderAdd,
  Share,
  Download,
  ChatLineRound,
  Delete,
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import CommentSection from '@/components/CommentSection.vue'
import AddToPlaylistDialog from '@/components/AddToPlaylistDialog.vue'
import { useUserStore } from '@/store/userStore'

const route = useRoute()
const router = useRouter()
const playerStore = usePlayerStore()
const loading = ref(false)
const playlist = ref(null)
const songList = ref([])
const addDialogRef = ref(null)

const userStore = useUserStore()
const isCollected = ref(false) // 这里需要根据后端返回的详情数据初始化

// 新增：跳转歌手详情
const toArtistDetail = (id) => {
  if (id) router.push(`/artist/${id}`)
}

const loadData = async (id) => {
  loading.value = true
  try {
    const res = await getPlaylistDetail(id)
    // 兼容不同的后端返回结构
    if (res.code === 200) {
      playlist.value = res.data.playlist
      songList.value = res.data.songs || []
      isCollected.value = res.data.isCollected
      console.log('歌单信息', res)

      // console.log("歌单信息",res);
    }
  } catch (e) {
    console.error(e)
    ElMessage.error('获取歌单详情失败')
  } finally {
    loading.value = false
  }
}

// 辅助：上报播放量
const reportPlay = async () => {
  if (playlist.value && playlist.value.id) {
    try {
      await incrementPlaylistView(playlist.value.id)
      // 前端本地手动 +1，让用户立刻看到变化 (体验更好)
      // 注意：这只是视觉欺骗，实际受后端 Redis 限制，刷新页面后会变回真实数据
      if (playlist.value.playCount === undefined) playlist.value.playCount = 0
      playlist.value.playCount++

      // 同时更新左侧列表的数据 (如果有显示播放量的话)
      const p = createdPlaylists.value.find((p) => p.id === currentId.value)
      if (p) p.playCount = (p.playCount || 0) + 1
    } catch (e) {
      // 忽略报错，统计失败不影响听歌
    }
  }
}

// 播放逻辑
const playAll = () => {
  if (!songList.value.length) return
  playerStore.createQueueFromPlaylist(playlist.value.title, songList.value)
  ElMessage.success('开始播放')
  reportPlay()
}

const playOne = (song) => {
  playerStore.addToQueue(song)
  playerStore.playSong(song)
}

const addToQueue = (song) => {
  playerStore.addToQueue(song)
  ElMessage.success('已添加到播放列表')
}

const addAllToCurrent = () => {
  songList.value.forEach((s) => playerStore.addToQueue(s))
  ElMessage.success('已添加到播放列表')
}

const collectSong = (song) => {
  if (addDialogRef.value) {
    addDialogRef.value.open([song.id])
  }
}

// 收藏歌单
// const collectPlaylist = () => {
//   ElMessage.info('收藏功能开发中')
// }

const handleCollect = async () => {
  try {
    const res = await collectPlaylist(playlist.value.id)
    if (res.code === 200) {
      isCollected.value = !isCollected.value
      ElMessage.success(res.data) // 显示“收藏成功”或“已取消收藏”
    }
  } catch (e) {
    console.error(e)
  }
}

const toSongDetail = (id) => {
  router.push(`/song/${id}`)
}

// 跳转专辑详情
const toAlbumDetail = (id) => {
  if (id) router.push(`/album/${id}`)
}

const scrollToComments = () => {
  document
    .getElementById('comment-section')
    ?.scrollIntoView({ behavior: 'smooth' })
}

// 工具函数
const formatTime = (t) => (t ? t.split(' ')[0] : '')
const formatDuration = (s) => {
  const m = Math.floor(s / 60)
    .toString()
    .padStart(2, '0')
  const sec = (s % 60).toString().padStart(2, '0')
  return `${m}:${sec}`
}
const getArtistName = (name) => (Array.isArray(name) ? name.join('/') : name)
const splitTags = (tags) => {
  if (!tags) return []
  return typeof tags === 'string' ? tags.split(',') : tags
}

const displayTags = computed(() => {
  const rawTags = playlist.value?.tags
  if (!rawTags) return []

  // 情况1：如果是你提供的对象结构 { 语种: ['华语'], 风格: ['说唱'] ... }
  if (typeof rawTags === 'object' && !Array.isArray(rawTags)) {
    const list = []
    // 遍历对象的所有值
    Object.values(rawTags).forEach((val) => {
      if (Array.isArray(val)) {
        // 如果值是数组，解构并加入列表
        list.push(...val)
      } else if (typeof val === 'string' && val.trim()) {
        // 如果值是字符串，直接加入
        list.push(val)
      }
    })
    return list
  }

  // 情况2：如果是字符串 "华语,流行" (旧数据兼容)
  if (typeof rawTags === 'string') {
    return rawTags.split(',').filter((t) => t.trim())
  }

  // 情况3：如果是数组 ['华语', '流行']
  if (Array.isArray(rawTags)) {
    return rawTags
  }

  return []
})

onMounted(() => {
  if (route.params.id) {
    loadData(route.params.id)
  }
})

watch(
  () => route.params.id,
  (newId) => {
    if (newId) loadData(newId)
  }
)
</script>

<style scoped>
.playlist-detail-page {
  padding: 35px;
  max-width: 980px;
  margin: 0 auto;
  background: #fff;
  border: 1px solid #d3d3d3;
  min-height: 600px;
}

.content-container {
  width: 100%;
}

/* 头部样式复用 */
.detail-header {
  display: flex;
  margin-bottom: 30px;
}
.cover-wrap {
  position: relative;
  width: 200px;
  height: 200px;
  border: 1px solid #ccc;
  padding: 3px;
  margin-right: 30px;
  flex-shrink: 0;
}
.cover-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.info-wrap {
  flex: 1;
}
.title-row {
  display: flex;
  align-items: center;
  margin-bottom: 12px;
}
.tag {
  margin-right: 10px;
}
.title-row h2 {
  font-size: 20px;
  font-weight: normal;
  margin: 0;
}

.creator-row {
  display: flex;
  align-items: center;
  margin-bottom: 20px;
  color: #666;
  font-size: 12px;
}
.creator-row .nickname {
  margin: 0 10px;
  color: #0c73c2;
  cursor: pointer;
}
.creator-row .nickname:hover {
  text-decoration: underline;
}

.actions-row {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
}
.add-to-queue-btn {
  padding: 8px;
  margin-left: -1px;
  border-left: 1px solid rgba(255, 255, 255, 0.2);
}

.desc-row {
  font-size: 12px;
  color: #666;
  margin-bottom: 5px;
  line-height: 1.6;
}
.tag-text {
  color: #0c73c2;
  margin-right: 10px;
  cursor: pointer;
}
.description {
  display: -webkit-box;
  -webkit-box-orient: vertical;
  line-clamp: 3;
  overflow: hidden;
}

/* 歌曲列表样式复用 */
.table-header {
  display: flex;
  justify-content: space-between;
  border-bottom: 2px solid #c20c0c;
  padding-bottom: 5px;
  align-items: flex-end;
  margin-top: 30px;
}
.table-header h3 {
  font-size: 20px;
  font-weight: normal;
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
.action-cell {
  color: #999;
}
.action-cell .el-icon {
  margin-right: 8px;
  cursor: pointer;
}
.action-cell .el-icon:hover {
  color: #666;
}

.link-text {
  cursor: pointer;
}
.link-text:hover {
  text-decoration: underline;
  color: #333;
}

/* 歌曲时长 & 悬浮操作区样式 */
.duration-cell {
  position: relative;
  display: flex;
  align-items: center;
  height: 24px;
}

.hover-actions {
  display: none;
  align-items: center;
  /* 已经在 flex 容器中，无需 absolute，或者可以 absolute 覆盖 */
}

/* 核心逻辑：悬浮行时，隐藏时长，显示图标 */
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
  transition: color 0.2s;
}
.act-btn:hover {
  color: #666;
}

#comment-section {
  margin-top: 40px;
}
</style>
