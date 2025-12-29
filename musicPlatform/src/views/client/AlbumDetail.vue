<template>
  <div class="album-detail-container">
    <div class="main-layout shadow-card" v-if="detail.album">
      <div class="left-section">
        <div class="album-info-header">
          <div class="cover-wrap">
            <el-image
              :src="detail.album.cover || defaultCover"
              class="cover-img"
              fit="cover"
            />
            <span class="vinyl-mask"></span>
          </div>
          <div class="info-content">
            <div class="title-row">
              <el-tag size="small" type="danger" effect="dark" class="type-tag"
                >专辑</el-tag
              >
              <h2 class="album-title">{{ detail.album.name }}</h2>
            </div>

            <div class="meta-info">
              <p class="info-item">
                <span class="label">歌手：</span>
                <template v-if="Array.isArray(detail.album.artistId)">
                  <span
                    v-for="(name, idx) in detail.album.artistName"
                    :key="idx"
                    class="artist-links"
                  >
                    <span
                      class="link-text"
                      @click="toArtistDetail(detail.album.artistId[idx])"
                      >{{ name }}</span
                    >
                    <span v-if="idx < detail.album.artistName.length - 1">
                      /
                    </span>
                  </span>
                </template>
              </p>
              <p class="info-item">
                <span class="label">发行时间：</span
                >{{ detail.album.releaseDate }}
              </p>
              <p class="info-item" v-if="detail.album.company">
                <span class="label">发行公司：</span>{{ detail.album.company }}
              </p>
            </div>

            <div class="operation-bar">
              <el-button-group class="play-group">
                <el-button
                  type="danger"
                  :icon="VideoPlay"
                  @click="handlePlayAll"
                  >播放全部</el-button
                >
                <el-button
                  type="danger"
                  :icon="Plus"
                  @click="handleAddAllToQueue"
                />
              </el-button-group>
              <el-button :icon="FolderAdd" @click="handleCollectAll"
                >收藏</el-button
              >
              <el-button :icon="Download">下载</el-button>
            </div>
          </div>
        </div>

        <div class="song-list-section">
          <div class="section-hd">
            <h3 class="title">包含歌曲</h3>
            <span class="count">{{ detail.songs.length }} 首歌</span>
          </div>

          <el-table
            :data="detail.songs"
            stripe
            class="modern-table"
            row-class-name="song-row"
          >
            <el-table-column type="index" width="55" align="center">
              <template #default="scope">
                <span class="index-num">{{ scope.$index + 1 }}</span>
              </template>
            </el-table-column>

            <el-table-column label="歌曲标题" min-width="250">
              <template #default="{ row }">
                <div class="song-title-cell">
                  <span
                    class="main-title link-text"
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

            <el-table-column label="时长" width="90">
              <template #default="{ row }">{{
                formatTime(row.duration)
              }}</template>
            </el-table-column>

            <el-table-column label="歌手" min-width="150">
              <template #default="{ row }">
                <div class="artist-cell">
                  <span v-for="(name, idx) in row.artistName" :key="idx">
                    <span
                      class="link-text secondary"
                      @click="toArtistDetail(row.artistId[idx])"
                      >{{ name }}</span
                    >
                    <span v-if="idx < row.artistName.length - 1"> / </span>
                  </span>
                </div>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <div class="album-desc-card" v-if="detail.album.description">
          <h4 class="title-dot">专辑介绍</h4>
          <p class="desc-text">{{ detail.album.description }}</p>
        </div>
        <div id="comment-section">
          <CommentSection :id="detail.album.id" />
          <CommentSection
            v-if="detail.album.id"
            type="ALBUM"
            :targetId="detail.album.id"
          />
        </div>
      </div>

      <div class="right-section">
        <h3 class="side-hd">该歌手的其他专辑</h3>
        <div
          class="side-module"
          v-if="detail.otherAlbums && detail.otherAlbums.length"
        >
          <div class="other-album-list">
            <div
              v-for="item in detail.otherAlbums"
              :key="item.id"
              class="other-album-item"
              @click="toAlbumDetail(item.id)"
            >
              <div class="small-cover-wrap">
                <el-image :src="item.cover" fit="cover" class="small-cover" />
                <span class="small-vinyl"></span>
              </div>
              <div class="album-info">
                <p class="name link-text">{{ item.name }}</p>
                <p class="date">{{ item.releaseDate }}</p>
              </div>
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

    <CollectionAddDialog ref="addDialogRef" />
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { VideoPlay, Plus, FolderAdd, Download } from '@element-plus/icons-vue'
import { getAlbumDetail } from '@/api/modules/client'
import { usePlayerStore } from '@/store/playerStore'
import { ElMessage } from 'element-plus'
import CollectionAddDialog from '@/components/AddToPlaylistDialog.vue'
import CommentSection from '@/components/CommentSection.vue'

const route = useRoute()
const router = useRouter()
const playerStore = usePlayerStore()
const addDialogRef = ref(null)

const detail = ref({ album: null, songs: [], otherAlbums: [] })
const defaultCover =
  'https://p2.music.126.net/VnZiScyynqeG9sELnm1YTw==/109951165152000523.jpg'

const fetchData = async () => {
  const id = route.params.id
  if (!id) return
  try {
    const res = await getAlbumDetail(id)
    if (res.code === 200) {
      detail.value = res.data
    }
    console.log('专辑页面', res.data)
  } catch (error) {
    console.error('加载专辑失败', error)
  }
}

const toSongDetail = (id) => router.push(`/song/${id}`)
const toArtistDetail = (id) => router.push(`/artist/${id}`)
const toAlbumDetail = (id) => router.push(`/album/${id}`)
const formatTime = (s) =>
  `${Math.floor(s / 60)
    .toString()
    .padStart(2, '0')}:${Math.floor(s % 60)
    .toString()
    .padStart(2, '0')}`

const playOne = (song) => {
  playerStore.addToQueue(song)
  playerStore.playSong(song)
}
const addToQueue = (song) => {
  playerStore.addToQueue(song)
  ElMessage.success('已添加到播放列表')
}
const handlePlayAll = () => {
  if (detail.value.songs.length === 0) return
  playerStore.createQueueFromPlaylist(
    detail.value.album.name,
    detail.value.songs
  )
  ElMessage.success('开始播放专辑歌曲')
}
const handleAddAllToQueue = () => {
  detail.value.songs.forEach((s) => playerStore.addToQueue(s))
  ElMessage.success('已全部添加到播放列表')
}

const handleCollectAll = () => {
  const ids = detail.value.songs.map((s) => s.id)
  if (ids.length > 0) {
    addDialogRef.value.open(ids)
  } else {
    ElMessage.warning('歌曲为空')
  }
}
const collectSong = (song) => {
  addDialogRef.value.open([song.id])
}

watch(
  () => route.params.id,
  (newId) => {
    if (newId) fetchData()
  }
)
onMounted(fetchData)
</script>

<style scoped lang="scss">
$primary-color: #c20c0c;
$text-main: #333;
$text-light: #666;
$border-color: #d3d3d3;
$bg-gray: #f5f5f5;

#comment-section {
  margin-top: 50px;
}
.album-detail-container {
  background: $bg-gray;
  min-height: 100vh;
  padding: 30px 0;
}

.main-layout {
  max-width: 1080px;
  margin: 0 auto;
  background: #fff;
  display: flex;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid $border-color;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.05);
}

.left-section {
  flex: 1;
  padding: 35px;
  border-right: 1px solid #eee;
}

/* 头部信息美化 */
.album-info-header {
  display: flex;
  gap: 40px;
  margin-bottom: 40px;

  .cover-wrap {
    position: relative;
    width: 209px;
    height: 177px;
    flex-shrink: 0;

    .cover-img {
      width: 177px;
      height: 177px;
      border: 1px solid #d5d5d5;
      position: relative;
      z-index: 2;
    }

    .vinyl-mask {
      position: absolute;
      top: 0;
      right: 0;
      width: 209px;
      height: 177px;
      background: url('https://s2.music.126.net/style/web2/img/coverall.png?0151f1583863484f2203716616428c5a')
        no-repeat -845px -380px;
      z-index: 1;
    }
  }

  .info-content {
    flex: 1;
    .title-row {
      display: flex;
      align-items: center;
      gap: 12px;
      margin-bottom: 20px;
      .type-tag {
        border-radius: 4px;
        padding: 0 8px;
      }
      .album-title {
        font-size: 24px;
        color: #333;
        margin: 0;
        font-weight: 500;
      }
    }

    .meta-info {
      margin-bottom: 25px;
      .info-item {
        color: #666;
        font-size: 13px;
        margin: 10px 0;
        .label {
          color: #999;
        }
        .link-text {
          color: #0c73c2;
          &:hover {
            text-decoration: underline;
          }
        }
      }
    }
  }
}

/* 操作栏 */
.operation-bar {
  display: flex;
  gap: 12px;
  .el-button {
    border-radius: 20px;
  }
  .play-group .el-button {
    border-radius: 0;
    &:first-child {
      border-top-left-radius: 20px;
      border-bottom-left-radius: 20px;
    }
    &:last-child {
      border-top-right-radius: 20px;
      border-bottom-right-radius: 20px;
      margin-left: -1px;
    }
  }
}

/* 歌曲列表标题 */
.section-hd {
  display: flex;
  align-items: baseline;
  gap: 20px;
  border-bottom: 2px solid $primary-color;
  padding-bottom: 8px;
  margin-bottom: 15px;
  .title {
    font-size: 20px;
    font-weight: normal;
    margin: 0;
    color: #333;
  }
  .count {
    color: #666;
    font-size: 12px;
  }
}

/* 现代化表格 */
.modern-table {
  :deep(.el-table__header) {
    th {
      background: #f8f8f8;
      color: #666;
      font-weight: normal;
    }
  }
  .index-num {
    color: #999;
  }

  .song-title-cell {
    display: flex;
    align-items: center;
    justify-content: space-between;
    .main-title {
      color: $text-main;
    }
    .hover-actions {
      display: none;
      gap: 12px;
      .act-btn {
        font-size: 18px;
        color: #999;
        cursor: pointer;
        &:hover {
          color: $primary-color;
        }
      }
    }
  }

  .song-row:hover {
    .hover-actions {
      display: flex;
    }
  }
}

/* 专辑介绍卡片 */
.album-desc-card {
  margin-top: 40px;
  .title-dot {
    display: flex;
    align-items: center;
    font-size: 16px;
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
  .desc-text {
    font-size: 14px;
    color: #666;
    line-height: 2;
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
  }

  .other-album-list {
    .other-album-item {
      display: flex;
      gap: 12px;
      margin-bottom: 20px;
      cursor: pointer;
      &:hover {
        .name {
          color: #0c73c2;
        }
      }

      .small-cover-wrap {
        position: relative;
        width: 60px;
        height: 50px;
        flex-shrink: 0;
        .small-cover {
          width: 50px;
          height: 50px;
          border: 1px solid #eee;
          z-index: 2;
          position: relative;
        }
        .small-vinyl {
          position: absolute;
          right: 0;
          top: 0;
          width: 60px;
          height: 50px;
          background: url('https://s2.music.126.net/style/web2/img/coverall.png?0151f1583863484f2203716616428c5a')
            no-repeat -845px -380px;
          background-size: 240px;
          z-index: 1;
        }
      }

      .album-info {
        flex: 1;
        overflow: hidden;
        .name {
          font-size: 13px;
          color: #333;
          margin: 0 0 5px;
          white-space: nowrap;
          overflow: hidden;
          text-overflow: ellipsis;
        }
        .date {
          font-size: 12px;
          color: #999;
        }
      }
    }
  }

  .download-card {
    margin-top: 40px;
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
          font-size: 28px;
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
    }
  }
}

.link-text {
  cursor: pointer;
  &:hover {
    color: #0c73c2;
    text-decoration: underline;
  }
}
.secondary {
  color: #666;
  font-size: 12px;
}
</style>
