<template>
  <div class="my-music-container">
    <div class="sidebar">
      <div class="sidebar-group">
        <div class="group-title" @click="toggleGroup('created')">
          <el-icon :class="{ expanded: groups.created }"
            ><CaretRight
          /></el-icon>
          创建的歌单 <span class="count">({{ createdPlaylists.length }})</span>
          <el-button link class="add-btn" @click.stop="createPlaylistDialog">
            <el-icon><Plus /></el-icon>
          </el-button>
        </div>
        <ul v-show="groups.created" class="playlist-nav">
          <li
            v-for="p in createdPlaylists"
            :key="p.id"
            :class="{ active: currentId === p.id }"
            @click="selectPlaylist(p.id)"
          >
            <div class="nav-cover"><img :src="p.cover || 'default.png'" /></div>
            <div class="nav-info">
              <div class="nav-name">{{ p.title }}</div>
              <div class="nav-count">{{ p.songCount }}首</div>
            </div>
            <!-- 悬浮操作图标 -->
            <div class="nav-actions">
              <el-icon
                class="action-icon"
                title="编辑"
                @click.stop="openEditDialog(p)"
                ><Edit
              /></el-icon>
              <el-icon
                class="action-icon"
                title="删除"
                @click.stop="handleDeletePlaylist(p)"
                ><Delete
              /></el-icon>
            </div>
          </li>
        </ul>
      </div>

      <div class="sidebar-group">
        <div class="group-title" @click="toggleGroup('collected')">
          <el-icon :class="{ expanded: groups.collected }"
            ><CaretRight
          /></el-icon>
          收藏的歌单
          <span class="count">({{ collectedPlaylists.length }})</span>
        </div>
        <ul v-show="groups.collected" class="playlist-nav">
          <li
            v-for="p in collectedPlaylists"
            :key="p.id"
            :class="{ active: currentId === p.id }"
            @click="selectPlaylist(p.id)"
          >
            <div class="nav-cover"><img :src="p.cover || 'default.png'" /></div>
            <div class="nav-info">
              <div class="nav-name">{{ p.title }}</div>
              <div class="nav-count">{{ p.songCount || 0 }}首</div>
            </div>
            <div class="nav-actions">
              <el-icon
                class="action-icon"
                title="取消收藏"
                @click.stop="handleUncollect(p)"
                ><Delete
              /></el-icon>
            </div>
          </li>
        </ul>
      </div>
    </div>

    <div class="main-content" v-loading="loading">
      <div v-if="currentPlaylist" class="playlist-detail">
        <div class="detail-header">
          <div class="cover-wrap">
            <img :src="currentPlaylist.cover || 'default.png'" />
            <!-- 点击封面遮罩打开编辑弹窗 -->
            <div class="cover-mask" @click="triggerCoverUpload">
              <span class="edit-text">编辑封面</span>
            </div>
          </div>

          <div class="info-wrap">
            <div class="title-row">
              <el-tag type="danger" effect="dark" class="tag">歌单</el-tag>
              <h2>{{ currentPlaylist.title }}</h2>
              <el-icon class="edit-icon" @click="editTitle"><Edit /></el-icon>
            </div>

            <div class="creator-row">
              <el-avatar :size="30" src="user_avatar.png" />
              <span class="nickname">用户ID: {{ currentPlaylist.userId }}</span>
              <span class="create-time"
                >{{ formatTime(currentPlaylist.createTime) }} 创建</span
              >
            </div>

            <div class="actions-row">
              <el-button-group class="play-btn-group">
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
              <!-- <el-button
                ><el-icon><FolderAdd /></el-icon> 收藏</el-button
              > -->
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
              <span v-for="tag in displayTags" :key="tag" class="tag-text">{{
                tag
              }}</span>
            </div>
            <div
              class="desc-row description"
              v-if="currentPlaylist.description"
            >
              介绍：{{ currentPlaylist.description }}
            </div>
          </div>
        </div>

        <div class="song-table-wrapper">
          <div class="table-header">
            <h3>
              歌曲列表 <span class="sub-text">{{ songList.length }}首歌</span>
            </h3>
            <div class="play-count">
              播放：<span class="red">{{ currentPlaylist.playCount || 0 }}</span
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

            <!-- 标题列：支持跳转 -->
            <el-table-column prop="title" label="歌曲标题" min-width="200">
              <template #default="{ row }">
                <span
                  class="song-title link-text"
                  @click.stop="toSongDetail(row.id)"
                >
                  {{ row.title }}
                </span>
              </template>
            </el-table-column>

            <!-- 时长列：包含悬浮操作 -->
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
                    <el-tooltip content="删除" placement="top">
                      <el-icon class="act-btn" @click.stop="removeSong(row)"
                        ><Delete
                      /></el-icon>
                    </el-tooltip>
                  </div>
                </div>
              </template>
            </el-table-column>

            <!-- 歌手列：支持跳转 -->
            <el-table-column
              prop="artistName"
              label="歌手"
              width="150"
              show-overflow-tooltip
            >
              <template #default="{ row }">
                <template v-if="Array.isArray(row.artistName)">
                  <span v-for="(name, idx) in row.artistName" :key="idx">
                    <span
                      class="link-text"
                      @click.stop="
                        toArtistDetail(row.artistId ? row.artistId[idx] : null)
                      "
                    >
                      {{ name }}
                    </span>
                    <span v-if="idx < row.artistName.length - 1"> / </span>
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

            <!-- 专辑列：支持跳转 -->
            <el-table-column
              prop="albumName"
              label="专辑"
              width="180"
              show-overflow-tooltip
            >
              <template #default="{ row }">
                <!-- 复用歌手列的数组/非数组判断逻辑 -->
                <template v-if="Array.isArray(row.albumName)">
                  <span v-for="(album, idx) in row.albumName" :key="idx">
                    <!-- 对齐歌手列的点击事件逻辑，兼容 albumId 为数组的情况 -->
                    <span
                      class="link-text"
                      @click.stop="
                        toAlbumDetail(row.albumId ? row.albumId[idx] : null)
                      "
                    >
                      {{ album }}
                    </span>
                    <!-- 末尾不显示分隔符，和歌手列保持一致 -->
                    <span v-if="idx < row.albumName.length - 1"> / </span>
                  </span>
                </template>
                <!-- 非数组格式，直接展示并跳转 -->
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

        <!-- 🔥 恢复：评论区 -->
        <div id="comment-section">
          <!-- <CommentSection :id="currentPlaylist.id" /> -->
          <CommentSection
            v-if="currentPlaylist.id"
            type="PLAYLIST"
            :targetId="currentPlaylist.id"
          />
        </div>
      </div>

      <!-- 空状态 (仿网易云) -->
      <div v-else class="empty-state-wrapper">
        <div class="empty-content">
          <el-icon class="empty-icon"><Headset /></el-icon>
          <p class="empty-text">选择左侧歌单，开始你的音乐之旅</p>
        </div>
      </div>
    </div>

    <AddToPlaylistDialog ref="addDialogRef" />

    <PlaylistEditDialog
      ref="editDialogRef"
      @refresh="loadSidebar"
      @edit-cover="handleCropRequest"
    />

    <CoverCropperDialog ref="cropperDialogRef" @success="handleCoverSuccess" />

    <input
      type="file"
      ref="fileInputRef"
      style="display: none"
      accept="image/*"
      @change="onFileSelected"
    />
  </div>
</template>

<script setup>
import { ref, onMounted, reactive, computed } from 'vue'
import { useRouter } from 'vue-router'
import { usePlayerStore } from '@/store/playerStore'
import {
  getMyPlaylists,
  getPlaylistDetail,
  createPlaylist,
  updatePlaylist,
  deletePlaylist,
  removeSongFromPlaylist,
  incrementPlaylistView,
  getCollectedPlaylists, // 获取收藏歌单列表
  collectPlaylist,
} from '@/api/modules/client'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  CaretRight,
  Plus,
  VideoPlay,
  FolderAdd,
  Share,
  Download,
  ChatLineRound,
  Edit,
  Star,
  Delete,
  Headset,
} from '@element-plus/icons-vue'
import AddToPlaylistDialog from '@/components/AddToPlaylistDialog.vue'
import PlaylistEditDialog from '@/components/PlaylistEditDialog.vue'
import CoverCropperDialog from '@/components/CoverCropperDialog.vue'
// 🔥 恢复：引入评论组件
import CommentSection from '@/components/CommentSection.vue'

const router = useRouter()
const editDialogRef = ref(null)
const cropperDialogRef = ref(null)
const fileInputRef = ref(null)

const playerStore = usePlayerStore()
const createdPlaylists = ref([])
const currentPlaylist = ref(null)
const songList = ref([])
const currentId = ref(null)
const loading = ref(false)
const addDialogRef = ref(null)

const groups = reactive({ created: true, collected: false })

// --- 跳转逻辑 ---
const toSongDetail = (id) => {
  if (id) router.push(`/song/${id}`)
}
const toArtistDetail = (id) => {
  if (id) router.push(`/artist/${id}`)
}
const toAlbumDetail = (id) => {
  if (id) router.push(`/album/${id}`)
}
const splitTags = (tags) => {
  if (!tags) return []
  return typeof tags === 'string' ? tags.split(',') : tags
}

const displayTags = computed(() => {
  const rawTags = currentPlaylist.value?.tags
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

const collectedPlaylists = ref([])

// 1. 初始化
// const loadSidebar = async () => {
//   try {
//     const res = await getMyPlaylists()
//     createdPlaylists.value = res.data || []

//     if (currentId.value) {
//       const exists = createdPlaylists.value.find(
//         (p) => p.id === currentId.value
//       )
//       if (exists) {
//         selectPlaylist(currentId.value)
//       } else if (createdPlaylists.value.length > 0) {
//         selectPlaylist(createdPlaylists.value[0].id)
//       } else {
//         currentId.value = null
//         currentPlaylist.value = null
//       }
//     } else if (createdPlaylists.value.length > 0) {
//       selectPlaylist(createdPlaylists.value[0].id)
//     }
//   } catch (e) {
//     console.error('加载列表失败', e)
//   }
// }


const loadSidebar = async () => {
  try {
    // 并行获取数据提高效率
    const [createdRes, collectedRes] = await Promise.all([
      getMyPlaylists(),
      getCollectedPlaylists() 
    ]);
    
    createdPlaylists.value = createdRes.data || [];
    collectedPlaylists.value = collectedRes.data || [];
    console.log('collectedPlaylists:', collectedPlaylists.value);

    // 默认选中逻辑：
    // 如果没有选中的歌单，优先选“创建”的第一个，没有则选“收藏”的第一个
    if (!currentId.value) {
      if (createdPlaylists.value.length > 0) {
        selectPlaylist(createdPlaylists.value[0].id);
      } else if (collectedPlaylists.value.length > 0) {
        selectPlaylist(collectedPlaylists.value[0].id);
      }
    }
  } catch (e) {
    console.error('加载歌单列表失败', e);
  }
};

// 取消收藏歌单
const handleUncollect = (playlist) => {
  ElMessageBox.confirm(
    `确定要取消收藏歌单 "${playlist.title}" 吗？`,
    '取消收藏确认',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    }
  )
    .then(async () => {
      try {
        // 调用后端接口（通常收藏和取消收藏是同一个 toggle 接口）
        const res = await collectPlaylist(playlist.id);
        if (res.code === 200) {
          ElMessage.success('已取消收藏');
          
          // 1. 从本地数组中移除，避免重新请求后端
          collectedPlaylists.value = collectedPlaylists.value.filter(
            (p) => p.id !== playlist.id
          );

          // 2. 如果当前正在查看的就是这个被取消收藏的歌单，则清空详情页显示
          if (currentId.value === playlist.id) {
            currentId.value = null;
            currentPlaylist.value = null;
            songList.value = [];
          }
        }
      } catch (e) {
        console.error('取消收藏失败', e);
      }
    })
    .catch(() => {});
};
// 2. 选择歌单
const selectPlaylist = async (id) => {
  currentId.value = id
  loading.value = true
  try {
    const res = await getPlaylistDetail(id)
    if (res.data) {
      currentPlaylist.value = res.data.playlist || res.data
      songList.value = res.data.songs || []
    }
  } finally {
    loading.value = false
  }
}

// 辅助：上报播放量
const reportPlay = async () => {
  if (currentPlaylist.value && currentPlaylist.value.id) {
    try {
      await incrementPlaylistView(currentPlaylist.value.id)
      // 前端本地手动 +1，让用户立刻看到变化 (体验更好)
      // 注意：这只是视觉欺骗，实际受后端 Redis 限制，刷新页面后会变回真实数据
      if (currentPlaylist.value.playCount === undefined)
        currentPlaylist.value.playCount = 0
      currentPlaylist.value.playCount++

      // 同时更新左侧列表的数据 (如果有显示播放量的话)
      const p = createdPlaylists.value.find((p) => p.id === currentId.value)
      if (p) p.playCount = (p.playCount || 0) + 1
    } catch (e) {
      // 忽略报错，统计失败不影响听歌
    }
  }
}

// 3. 播放全部
const playAll = () => {
  if (songList.value.length === 0) {
    ElMessage.warning('此歌单暂无歌曲')
    return
  }
  playerStore.createQueueFromPlaylist(
    currentPlaylist.value.title,
    songList.value
  )
  ElMessage.success('已开始播放列表')

  // 触发计数
  reportPlay()
}

// 4. 播放单曲
const playOne = (song) => {
  playerStore.addToQueue(song)
  playerStore.playSong(song)
}

// 5. 添加到下一首
const addToQueue = (song) => {
  playerStore.addToQueue(song)
  ElMessage.success('已添加到播放列表')
}

// 6. 添加全部到当前队列
const addAllToCurrent = () => {
  if (songList.value.length === 0) {
    ElMessage.warning('此歌单暂无歌曲')
    return
  }
  songList.value.forEach((s) => playerStore.addToQueue(s))
  ElMessage.success('已将全部歌曲添加到当前播放')
}

// 打开信息编辑弹窗 (只有文本)
const openEditDialog = (playlist) => {
  editDialogRef.value.open(playlist)
}

// 删除歌单
const handleDeletePlaylist = (playlist) => {
  ElMessageBox.confirm(
    `确定要删除歌单 "${playlist.title}" 吗？此操作不可恢复。`,
    '删除确认',
    {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    }
  )
    .then(async () => {
      try {
        await deletePlaylist(playlist.id)
        ElMessage.success('删除成功')
        loadSidebar()
      } catch (e) {
        ElMessage.error('删除失败')
      }
    })
    .catch(() => {})
}

// 标题编辑
const editTitle = () => {
  ElMessageBox.prompt('请输入新标题', '编辑歌单', {
    inputValue: currentPlaylist.value.title,
    inputPattern: /\S/,
    inputErrorMessage: '标题不能为空',
  })
    .then(async ({ value }) => {
      await updatePlaylist({ id: currentId.value, title: value })
      currentPlaylist.value.title = value
      const p = createdPlaylists.value.find(
        (item) => item.id === currentId.value
      )
      if (p) p.title = value
    })
    .catch(() => {})
}

// 触发封面上传 (详情页直接点击)
const triggerCoverUpload = () => {
  if (currentPlaylist.value) {
    cropperDialogRef.value.open(
      null,
      currentPlaylist.value.id,
      currentPlaylist.value.cover
    )
  }
}

// 处理来自 PlaylistEditDialog 的“编辑封面”请求
const handleCropRequest = (playlistId) => {
  const target = createdPlaylists.value.find((p) => p.id === playlistId)
  const coverUrl = target ? target.cover : ''
  cropperDialogRef.value.open(null, playlistId, coverUrl)
}

// 详情页隐藏 input 的 change 事件
const onFileSelected = (e) => {
  const file = e.target.files[0]
  if (file && currentPlaylist.value) {
    cropperDialogRef.value.open(file, currentPlaylist.value.id)
  }
  e.target.value = ''
}

// 封面上传成功回调
const handleCoverSuccess = (newUrl) => {
  if (currentPlaylist.value) {
    currentPlaylist.value.cover = newUrl
  }
  const p = createdPlaylists.value.find((item) => item.id === currentId.value)
  if (p) p.cover = newUrl

  if (editDialogRef.value) {
    editDialogRef.value.updateCoverPreview(newUrl)
  }
}

// 滚动到评论区
const scrollToComments = () => {
  const commentEl = document.getElementById('comment-section')
  if (commentEl) {
    commentEl.scrollIntoView({ behavior: 'smooth' })
  }
}

// 辅助
const toggleGroup = (key) => (groups[key] = !groups[key])
const createPlaylistDialog = () => {
  ElMessageBox.prompt('请输入歌单标题', '新建歌单', {
    confirmButtonText: '创建',
    cancelButtonText: '取消',
    inputPattern: /\S/,
    inputErrorMessage: '标题不能为空',
  })
    .then(async ({ value }) => {
      await createPlaylist(value)
      ElMessage.success('创建成功')
      loadSidebar()
    })
    .catch(() => {})
}

const getArtistName = (name) => (Array.isArray(name) ? name.join('/') : name)
const formatTime = (t) => (t ? t.split(' ')[0] : '')
const formatDuration = (s) => {
  const m = Math.floor(s / 60)
    .toString()
    .padStart(2, '0')
  const sec = (s % 60).toString().padStart(2, '0')
  return `${m}:${sec}`
}
const collectSong = (song) => {
  addDialogRef.value.open([song.id])
}

// 删除歌曲逻辑
const removeSong = (song) => {
  if (!currentId.value) return

  ElMessageBox.confirm(
    `确定将歌曲 "${song.title}" 从歌单中移除吗？`,
    '移除歌曲',
    { confirmButtonText: '移除', cancelButtonText: '取消', type: 'warning' }
  )
    .then(async () => {
      try {
        // 1. 调用后端接口
        await removeSongFromPlaylist(currentId.value, song.id)

        // 2. 前端本地移除 (优化体验，无需刷新)
        const index = songList.value.findIndex((s) => s.id === song.id)
        if (index > -1) {
          songList.value.splice(index, 1)
        }

        // 3. 更新左侧列表的歌曲数量显示
        const p = createdPlaylists.value.find(
          (item) => item.id === currentId.value
        )
        if (p && p.songCount > 0) {
          p.songCount--
        }

        ElMessage.success('移除成功')
      } catch (e) {
        // 错误已由拦截器处理
      }
    })
    .catch(() => {
      // 取消操作
    })
}

onMounted(loadSidebar)
</script>

<style scoped>
.my-music-container {
  display: flex;
  height: calc(100vh - 70px - 72px);
  border: 1px solid #d3d3d3;
  background: #fff;
  max-width: 980px;
  margin: 0 auto;
}

.sidebar {
  width: 240px;
  background: #f9f9f9;
  border-right: 1px solid #d3d3d3;
  overflow-y: auto;
  padding-bottom: 50px;
}
.group-title {
  padding: 10px 15px;
  font-size: 14px;
  font-weight: bold;
  color: #000;
  cursor: pointer;
  display: flex;
  align-items: center;
}
.group-title .el-icon {
  transition: transform 0.2s;
  margin-right: 5px;
  color: #ccc;
}
.group-title .el-icon.expanded {
  transform: rotate(90deg);
}
.add-btn {
  margin-left: auto;
}

.playlist-nav {
  list-style: none;
  padding: 0;
  margin: 0;
}
.playlist-nav li {
  display: flex;
  padding: 8px 15px;
  cursor: pointer;
  align-items: center;
  position: relative;
}
.playlist-nav li:hover {
  background: #e6e6e6;
}
.playlist-nav li.active {
  background: #e6e6e6;
  color: #000;
}

.nav-cover img {
  width: 40px;
  height: 40px;
  margin-right: 10px;
}
.nav-info {
  flex: 1;
  overflow: hidden;
}
.nav-name {
  font-size: 12px;
  color: #000;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.nav-count {
  font-size: 12px;
  color: #999;
  margin-top: 2px;
}

.main-content {
  flex: 1;
  overflow-y: auto;
  padding: 40px;
}

.detail-header {
  display: flex;
  margin-bottom: 30px;
}
.cover-wrap {
  position: relative;
  width: 150px;
  height: 150px;
  border: 1px solid #ccc;
  padding: 3px;
  margin-right: 30px;
  flex-shrink: 0;
}
.cover-wrap img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.cover-mask {
  position: absolute;
  bottom: 0;
  left: 0;
  width: 100%;
  height: 24px;
  background: rgba(0, 0, 0, 0.5);
  color: #fff;
  text-align: center;
  line-height: 24px;
  font-size: 12px;
  display: none;
  cursor: pointer;
}
.cover-wrap:hover .cover-mask {
  display: block;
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
.edit-icon {
  margin-left: 10px;
  color: #999;
  cursor: pointer;
}
.edit-icon:hover {
  color: #666;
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
}
.actions-row {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
  /* align-items: center;
  flex-wrap: wrap; */
}
.play-btn-group {
  display: inline-flex;
  white-space: nowrap;
  vertical-align: middle;
}
.add-to-queue-btn {
  padding: 8px;
  margin-left: -1px;
  border-left: 1px solid rgba(255, 255, 255, 0.2);
}

.table-header {
  display: flex;
  justify-content: space-between;
  border-bottom: 2px solid #c20c0c;
  padding-bottom: 5px;
  align-items: flex-end;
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

.song-title {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 🔥 链接样式：鼠标悬浮变色、手型 */
.link-text {
  cursor: pointer;
}
.link-text:hover {
  text-decoration: underline;
  color: #333;
}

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

.nav-actions {
  display: none;
  position: absolute;
  right: 10px;
  top: 50%;
  transform: translateY(-50%);
}

.playlist-nav li:hover .nav-actions {
  display: flex;
  gap: 8px;
}

.action-icon {
  color: #999;
  font-size: 16px;
  padding: 4px;
}
.action-icon:hover {
  color: #333;
}

/* 🔥 空状态优化样式 */
.empty-state-wrapper {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: #999;
}
.empty-content {
  text-align: center;
}
.empty-icon {
  font-size: 80px;
  color: #e0e0e0;
  margin-bottom: 20px;
}
.empty-text {
  font-size: 14px;
}

/* 评论区样式 */
#comment-section {
  margin-top: 50px;
}

/* 标签 介绍 */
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
</style>
