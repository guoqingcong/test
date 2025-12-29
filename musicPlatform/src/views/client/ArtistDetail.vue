<template>
  <div class="artist-detail-container">
    <div class="main-layout shadow-card" v-if="detail.artist">
      <div class="left-section">
        <div
          class="artist-header-box"
          :style="{
            backgroundImage: `url(${detail.artist.avatar || defaultBanner})`,
          }"
        >
          <div class="header-mask">
            <div class="info-content">
              <h2 class="artist-name">{{ detail.artist.name }}</h2>
              <div
                class="artist-alias-wrapper"
                v-if="detail.artist.alias?.length"
              >
                <span
                  v-for="a in detail.artist.alias"
                  :key="a"
                  class="alias-tag"
                  >{{ a }}</span
                >
              </div>
              <div class="stats-mini">
                <span
                  ><strong>{{ detail.hotSongs.length }}</strong> 歌曲</span
                >
                <span
                  ><strong>{{ detail.albums.length || '--' }}</strong>
                  专辑</span
                >
              </div>
            </div>
          </div>
        </div>

        <el-tabs
          v-model="activeTab"
          class="custom-ncm-tabs"
          @tab-change="handleTabChange"
        >
          <el-tab-pane label="热门作品" name="hot">
            <div class="action-bar">
              <el-button-group>
                <el-button type="danger" :icon="VideoPlay" @click="playAll"
                  >播放全部</el-button
                >
                <el-button type="danger" :icon="Plus" @click="addAllToQueue" />
              </el-button-group>
              <el-button :icon="FolderAdd" @click="handleCollectHot50"
                >收藏热门50</el-button
              >
            </div>

            <el-table
              :data="detail.hotSongs"
              stripe
              class="modern-table"
              row-class-name="song-row"
            >
              <el-table-column type="index" width="50" align="center" />

              <el-table-column label="歌曲标题" min-width="250">
                <template #default="{ row }">
                  <div class="song-title-cell">
                    <span
                      class="link-text main-title"
                      @click="toSongDetail(row.id)"
                      >{{ row.title }}</span
                    >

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

              <el-table-column label="时长" width="80">
                <template #default="{ row }">{{
                  formatTime(row.duration)
                }}</template>
              </el-table-column>

              <el-table-column label="专辑" min-width="150">
                <template #default="{ row }">
                  <template v-if="Array.isArray(row.albumName)">
                    <span v-for="(name, idx) in row.albumName" :key="idx">
                      <span
                        class="link-text secondary-text"
                        @click="
                          toAlbumDetail(row.albumId ? row.albumId[idx] : null)
                        "
                      >
                        {{ name }}
                      </span>
                      <span v-if="idx < row.albumName.length - 1"> / </span>
                    </span>
                  </template>
                  <span v-else class="secondary-text">未知专辑</span>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>

          <el-tab-pane label="所有专辑" name="albums">
            <div class="album-grid">
              <div
                v-for="album in detail.albums"
                :key="album.id"
                class="album-card"
              >
                <div
                  class="album-cover-wrapper"
                  @click="toAlbumDetail(album.id)"
                >
                  <el-image
                    :src="album.cover || defaultAlbumCover"
                    fit="cover"
                    lazy
                  />
                  <div class="play-overlay">
                    <el-icon><VideoPlay /></el-icon>
                  </div>
                  <span class="vinyl-record"></span>
                </div>
                <p
                  class="album-name link-text"
                  :title="album.name"
                  @click="toAlbumDetail(album.id)"
                >
                  {{ album.name }}
                </p>
                <p class="album-date">{{ album.releaseDate }}</p>
              </div>
            </div>
          </el-tab-pane>

          <el-tab-pane label="艺人介绍" name="desc">
            <div class="artist-intro-card">
              <div class="intro-section">
                <h4 class="title-dot">个人简介</h4>
                <p class="intro-text">
                  {{ detail.artist.description || '暂无详细介绍' }}
                </p>
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>

        <div id="comment-section">
          <!-- <CommentSection :id="detail.artist.id" /> -->
          <CommentSection
            v-if="detail.artist.id"
            type="ARTIST"
            :targetId="detail.artist.id"
          />
        </div>
      </div>

      <div class="right-section">
        <div class="side-module">
          <h3 class="side-hd">相似歌手</h3>
          <div class="simi-artist-grid">
            <div
              v-for="item in similarArtists"
              :key="item.id"
              class="simi-item"
              @click="toArtistDetail(item.id)"
            >
              <div class="simi-avatar-wrapper">
                <el-image
                  :src="item.avatar || defaultAvatar"
                  fit="cover"
                  class="simi-img"
                />
              </div>
              <p class="simi-name" :title="item.name">{{ item.name }}</p>
            </div>
          </div>
        </div>

        <div class="side-module download-card">
          <h3 class="side-hd">多端下载</h3>
          <div class="client-icons">
            <div class="client-icon-item">
              <i class="icon-apple"></i><span>iOS</span>
            </div>
            <div class="client-icon-item">
              <i class="icon-windows"></i><span>PC</span>
            </div>
            <div class="client-icon-item">
              <i class="icon-android"></i><span>Android</span>
            </div>
          </div>
          <p class="sync-tip">同步歌单，随时畅听</p>
        </div>
      </div>
    </div>
  </div>

  <AddToPlaylistDialog ref="addDialogRef" />
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { VideoPlay, Plus, FolderAdd, Download } from '@element-plus/icons-vue'
import { getArtistDetail, getArtistAlbums } from '@/api/modules/client'
import { usePlayerStore } from '@/store/playerStore'
import { ElMessage, ElTooltip } from 'element-plus'
import AddToPlaylistDialog from '@/components/AddToPlaylistDialog.vue'
import CommentSection from '@/components/CommentSection.vue'

const route = useRoute()
const router = useRouter()
const playerStore = usePlayerStore()
const addDialogRef = ref(null)
// 补充
const defaultAvatar =
  'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'

// 默认图片
const defaultBanner =
  'https://p1.music.126.net/6y-U_9BfX27T1J4070z4aA==/109951165647004069.jpg'
const defaultAlbumCover =
  'https://p2.music.126.net/VnZiScyynqeG9sELnm1YTw==/109951165152000523.jpg'

// 数据定义
const activeTab = ref('hot')
const detail = ref({ artist: null, hotSongs: [], albums: [] })
const similarArtists = ref([])

// 加载数据
const initData = async () => {
  const id = route.params.id
  try {
    const res = await getArtistDetail(id)
    if (res.code === 200) {
      detail.value = {
        artist: res.data.artist,
        hotSongs: res.data.hotSongs,
        albums: [],
      }
      similarArtists.value = res.data.similarArtists || []
      console.log('总数据', res.data)

      console.log('相似歌手', similarArtists.value)
    }
  } catch (e) {
    console.error('获取歌手详情失败', e)
  }
}

// 格式化时间
const formatTime = (s) => {
  const m = Math.floor(s / 60)
    .toString()
    .padStart(2, '0')
  const sec = Math.floor(s % 60)
    .toString()
    .padStart(2, '0')
  return `${m}:${sec}`
}

// 标签切换处理
const handleTabChange = async (name) => {
  if (name === 'albums' && detail.value.albums.length === 0) {
    try {
      const res = await getArtistAlbums(route.params.id)
      detail.value.albums = res.data
    } catch (e) {
      console.error('获取专辑列表失败', e)
    }
  }
}

// 跳转逻辑
const toSongDetail = (id) => {
  if (id) router.push(`/song/${id}`)
}
const toArtistDetail = (id) => {
  if (id) router.push(`/artist/${id}`)
}
const toAlbumDetail = (id) => {
  if (id) router.push(`/album/${id}`)
}

// 播放逻辑
const playOne = (song) => {
  playerStore.addToQueue(song)
  playerStore.playSong(song)
}

//  添加到下一首
const addToQueue = (song) => {
  playerStore.addToQueue(song)
  ElMessage.success('已添加到播放列表')
}

// 播放全部
const playAll = () => {
  if (detail.value.hotSongs.length === 0) return
  playerStore.createQueueFromPlaylist(
    detail.value.artist.name,
    detail.value.hotSongs
  )
  ElMessage.success('开始播放歌手热门歌曲')
}

const addAllToQueue = () => {
  detail.value.hotSongs.forEach((s) => playerStore.addToQueue(s))
  ElMessage.success('已添加到播放列表')
}

// 收藏逻辑
// const collectSong = (song) => {
//   // 调用收藏API
//   ElMessage.success(`已收藏歌曲：${song.title}`)
// }

// const handleCollectHot50 = () => {
//   ElMessage.success('已收藏该歌手热门作品')
// }

const handleCollectHot50 = () => {
  // 收藏整个榜单其实就是收藏榜单里的所有歌
  const ids = detail.value.hotSongs.map((s) => s.id)
  if (ids.length > 0) {
    addDialogRef.value.open(ids)
  } else {
    ElMessage.warning('歌曲为空')
  }
}

// const CollectSong = (song) => {
//   addDialogRef.value.open([song.id])
//   ElMessage.success(`已收藏歌曲：${song.title}`)
// }

const collectSong = (song) => {
  addDialogRef.value.open([song.id])
}

// 监听路由变化和初始化
// watch(() => route.params.id, initData)

watch(
  () => route.params.id,
  (newId) => {
    if (newId) initData()
  }
)

onMounted(initData)
</script>

<style scoped lang="scss">
// 变量定义
$primary-color: #c20c0c;
$text-main: #333;
$text-light: #666;
$border-color: #d3d3d3;
$bg-gray: #f5f5f5;

.artist-detail-container {
  background: $bg-gray;
  min-height: 100vh;
  padding: 30px 0;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
}

.shadow-card {
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.05);
}

.main-layout {
  max-width: 1080px;
  margin: 0 auto;
  background: #fff;
  display: flex;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid $border-color;
}

.left-section {
  flex: 1;
  padding: 30px;
  border-right: 1px solid #eee;
}

/* 歌手头部样式 */
.artist-header-box {
  height: 320px;
  position: relative;
  background-size: cover;
  background-position: center 20%;
  border-radius: 12px;
  overflow: hidden;
  margin-bottom: 25px;
  transition: transform 0.3s ease;

  .header-mask {
    position: absolute;
    inset: 0;
    background: linear-gradient(to bottom, transparent 30%, rgba(0, 0, 0, 0.7));
    display: flex;
    align-items: flex-end;
    padding: 30px;

    .info-content {
      .artist-name {
        color: #fff;
        font-size: 32px;
        margin: 0;
        text-shadow: 0 2px 10px rgba(0, 0, 0, 0.5);
      }

      .artist-alias-wrapper {
        margin-top: 8px;
        .alias-tag {
          color: rgba(255, 255, 255, 0.8);
          font-size: 14px;
          margin-right: 10px;
          background: rgba(255, 255, 255, 0.1);
          padding: 2px 8px;
          border-radius: 4px;
          backdrop-filter: blur(4px);
        }
      }

      .stats-mini {
        margin-top: 15px;
        color: #eee;
        font-size: 13px;
        span {
          margin-right: 20px;
          strong {
            font-size: 16px;
            color: #fff;
          }
        }
      }
    }
  }
}

/* Tabs 样式 */
.custom-ncm-tabs {
  :deep(.el-tabs__header) {
    margin: 0 0 20px 0;
    background: #f8f8f8;
    border: 1px solid #ddd;
    border-radius: 4px;
  }
  :deep(.el-tabs__nav-wrap::after) {
    display: none;
  }
  :deep(.el-tabs__active-bar) {
    display: none;
  }
  :deep(.el-tabs__item) {
    height: 40px;
    padding: 0 25px !important;
    transition: all 0.2s;
    &.is-active {
      background: #fff;
      color: $primary-color;
      border-top: 2px solid $primary-color;
      font-weight: bold;
    }
  }
}

/* 操作栏样式 */
.action-bar {
  margin-bottom: 15px;
  display: flex;
  gap: 12px;
  align-items: center;

  .el-button-group {
    .el-button {
      border-radius: 0;
      &:first-child {
        border-top-left-radius: 20px;
        border-bottom-left-radius: 20px;
      }
      &:last-child {
        border-top-right-radius: 20px;
        border-bottom-right-radius: 20px;
      }
    }
  }

  .el-button {
    border-radius: 20px;
  }
}

/* 表格样式 */
.modern-table {
  --el-table-header-bg-color: #f9f9f9;
  border-radius: 4px;
  overflow: hidden;

  .song-title-cell {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 5px 0;

    .main-title {
      color: $text-main;
    }

    .hover-actions {
      display: flex;
      gap: 10px;
      opacity: 0;
      transition: opacity 0.2s;
    }
  }

  .song-row:hover .hover-actions {
    opacity: 1;
  }

  .act-btn {
    color: #999;
    cursor: pointer;
    font-size: 16px;
    &:hover {
      color: $primary-color;
    }
  }

  .link-text {
    color: $text-main;
    &:hover {
      color: #0c73c2;
      text-decoration: underline;
      cursor: pointer;
    }
  }

  .secondary-text {
    color: $text-light;
  }
}

/* 专辑网格样式 */
.album-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(145px, 1fr));
  gap: 25px 20px;
  padding: 10px 0;

  .album-card {
    .album-cover-wrapper {
      position: relative;
      width: 120px;
      height: 120px;
      margin-bottom: 10px;
      cursor: pointer;

      .el-image {
        width: 120px;
        height: 120px;
        border-radius: 4px;
        border: 1px solid rgba(0, 0, 0, 0.1);
        z-index: 2;
        position: relative;
      }

      .vinyl-record {
        position: absolute;
        top: 0;
        left: 0;
        width: 145px;
        height: 120px;
        background: url('https://s2.music.126.net/style/web2/img/coverall.png?0151f1583863484f2203716616428c5a')
          no-repeat -845px -380px;
        z-index: 1;
        transition: transform 0.3s ease;
      }

      .play-overlay {
        position: absolute;
        inset: 0;
        background: rgba(0, 0, 0, 0.2);
        display: flex;
        justify-content: center;
        align-items: center;
        color: #fff;
        font-size: 30px;
        opacity: 0;
        z-index: 3;
        transition: opacity 0.3s;
        border-radius: 4px;
      }

      &:hover {
        .vinyl-record {
          transform: translateX(20px);
        }
        .play-overlay {
          opacity: 1;
        }
      }
    }

    .album-name {
      font-size: 13px;
      font-weight: 500;
      margin: 5px 0;
      width: 140px;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .album-date {
      font-size: 12px;
      color: #999;
    }
  }
}

/* 艺人介绍样式 */
.artist-intro-card {
  line-height: 1.8;
  .title-dot {
    display: flex;
    align-items: center;
    font-size: 15px;
    margin-bottom: 15px;
    &:before {
      content: '';
      width: 4px;
      height: 16px;
      background: $primary-color;
      margin-right: 10px;
      border-radius: 2px;
    }
  }
  .intro-text {
    color: #444;
    font-size: 14px;
    white-space: pre-wrap;
    background: #f9f9f9;
    padding: 20px;
    border-radius: 8px;
  }
}

/* 右侧栏样式 */
.right-section {
  width: 280px;
  padding: 30px 20px;
  background: #fafafa;

  .side-hd {
    font-size: 14px;
    padding-bottom: 10px;
    border-bottom: 1px solid #ddd;
    margin-bottom: 20px;
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .simi-artist-list {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 15px;
    margin-bottom: 40px;

    .simi-item {
      text-align: center;
      cursor: pointer;
      .hover-scale {
        transition: transform 0.2s;
        border: 1px solid #eee;
        &:hover {
          transform: scale(1.1);
          border-color: $primary-color;
        }
      }
      .simi-name {
        font-size: 12px;
        margin-top: 8px;
        color: $text-main;
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
      }
    }
  }

  .download-card {
    .client-icons {
      display: flex;
      justify-content: space-around;
      margin: 20px 0;

      .client-icon-item {
        display: flex;
        flex-direction: column;
        align-items: center;
        color: $text-light;
        i {
          font-size: 32px;
          margin-bottom: 8px;
        }
        span {
          font-size: 12px;
        }
      }
    }

    .sync-tip {
      font-size: 12px;
      color: #999;
      text-align: center;
      margin-top: 10px;
    }
  }
}

/* 右侧栏相似歌手深度美化 */
.simi-artist-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr); // 保持3列
  gap: 20px 10px; // 上下间距20px，左右间距10px
  padding: 5px 0;

  .simi-item {
    display: flex;
    flex-direction: column;
    align-items: center; // 核心：让子元素水平居中
    cursor: pointer;
    transition: all 0.3s ease;

    &:hover {
      .simi-avatar-wrapper {
        transform: translateY(-4px); // 悬浮轻微上浮
        box-shadow: 0 6px 12px rgba(0, 0, 0, 0.15);
      }
      .simi-name {
        color: $primary-color;
      }
    }

    .simi-avatar-wrapper {
      width: 56px; // 调整尺寸：更小巧精致
      height: 56px;
      border-radius: 50%; // 圆形头像
      overflow: hidden;
      border: 1px solid #eee;
      background: #f0f0f0;
      transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);

      .simi-img {
        width: 100%;
        height: 100%;
        display: block;
      }
    }

    .simi-name {
      width: 100%;
      text-align: center;
      margin-top: 8px;
      font-size: 12px;
      color: #333;
      line-height: 1.4;

      /* 文字溢出省略 */
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
      padding: 0 2px;
    }
  }
}

/* 侧边栏整体标题优化 */
.side-hd {
  font-size: 13px;
  font-weight: bold;
  color: #333;
  padding-bottom: 8px;
  border-bottom: 1px solid #e2e2e2;
  margin-bottom: 16px;
}
</style>
