<template>
  <div class="search-page">
    <div class="search-container">
      <div class="search-summary">
        搜索“{{ route.query.q }}”，找到
        <span class="count">{{ total }}</span> 个{{ currentTypeName }}
      </div>

      <el-tabs
        v-model="activeTab"
        class="custom-tabs"
        @tab-change="handleTabChange"
        stretch
      >
        <el-tab-pane label="单曲" name="songs">
          <div class="result-list" v-loading="loading">
            <template v-if="results.songs.length > 0">
              <el-table :data="results.songs" stripe style="width: 100%" @row-dblclick="playSong">
                <el-table-column width="60" align="center">
                  <template #default="{ row }">
                    <span class="index-num">{{ (currentPage - 1) * pageSize + results.songs.indexOf(row) + 1 }}</span>
                  </template>
                </el-table-column>
                <el-table-column width="60" align="center">
                  <template #default="{ row }">
                    <el-icon class="play-btn" @click.stop="playSong(row)"><VideoPlay /></el-icon>
                  </template>
                </el-table-column>
                <el-table-column label="歌曲标题" min-width="200">
                  <template #default="{ row }">
                    <span class="song-title highlightable" @click.stop="toSongDetail(row.id)" v-html="highlight(row.title)"></span>
                    <span v-if="row.alias && row.alias.length" class="song-alias">({{ row.alias[0] }})</span>
                  </template>
                </el-table-column>
                <el-table-column label="歌手" width="200">
                  <template #default="{ row }">
                    <div class="artist-cell">
                      <template v-if="Array.isArray(row.artistName)">
                        <span v-for="(name, index) in row.artistName" :key="index">
                          <span 
                            class="link-text highlightable" 
                            @click.stop="toArtistDetail(row.artistId[index])" 
                            v-html="highlight(name)"
                          ></span>
                          <span v-if="index < row.artistName.length - 1" class="divider">/</span>
                        </span>
                      </template>
                      <template v-else>
                         <span 
                            class="link-text highlightable" 
                            @click.stop="toArtistDetail(row.artistId)" 
                            v-html="highlight(row.artistName)"
                          ></span>
                      </template>
                    </div>
                  </template>
                </el-table-column>
                <el-table-column label="专辑" width="200" show-overflow-tooltip>
                   <template #default="{ row }">
                    <span class="link-text" @click.stop="toAlbumDetail(row.albumId)" v-html="highlight(row.albumName)"></span>
                  </template>
                </el-table-column>
                <el-table-column label="时长" width="80">
                  <template #default="{ row }">{{ formatTime(row.duration) }}</template>
                </el-table-column>
              </el-table>
            </template>
            <el-empty v-else description="暂无相关单曲" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="歌手" name="artists">
          <div class="result-wrapper" v-loading="loading">
             <template v-if="results.artists.length > 0">
              <div class="artist-grid">
                <div v-for="item in results.artists" :key="item.id" class="artist-card" @click="toArtistDetail(item.id)">
                  <div class="cover-box">
                    <el-avatar :size="130" :src="item.picUrl || defaultCover" shape="square" fit="cover" />
                    <div class="mask"></div>
                  </div>
                  <div class="name-row">
                    <p class="name highlightable" v-html="highlight(item.name)"></p>
                    <el-icon class="user-icon" v-if="item.accountId"><User /></el-icon>
                  </div>
                </div>
              </div>
            </template>
            <el-empty v-else description="暂无相关歌手" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="专辑" name="albums">
          <div class="result-wrapper" v-loading="loading">
            <template v-if="results.albums.length > 0">
              <div class="album-grid">
                <div v-for="item in results.albums" :key="item.id" class="album-card">
                  <div class="album-cover" @click="toAlbumDetail(item.id)">
                    <img :src="item.cover || defaultCover" loading="lazy" />
                    <span class="mask"></span>
                    <div class="play-icon"><el-icon><VideoPlay /></el-icon></div>
                  </div>
                  <p class="name link-text highlightable" @click="toAlbumDetail(item.id)" v-html="highlight(item.name)"></p>
                  
                  <p class="artist">
                    <template v-if="Array.isArray(item.artistName)">
                      <span v-for="(name, index) in item.artistName" :key="index">
                        <span 
                          class="link-text highlightable" 
                          @click.stop="toArtistDetail(item.artistId[index])" 
                          v-html="highlight(name)"
                        ></span>
                        <span v-if="index < item.artistName.length - 1"> / </span>
                      </span>
                    </template>
                    <template v-else>
                      <span 
                        class="link-text highlightable" 
                        @click.stop="toArtistDetail(item.artistId)" 
                        v-html="highlight(item.artistName)"
                      ></span>
                    </template>
                  </p>
                  </div>
              </div>
            </template>
             <el-empty v-else description="暂无相关专辑" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="歌词" name="lyrics">
          <div class="lyric-list" v-loading="loading">
             <template v-if="results.lyrics.length > 0">
              <div v-for="item in results.lyrics" :key="item.id" class="lyric-item">
                <div class="song-info">
                  <el-button circle size="small" @click="playSong(item)">
                    <el-icon><VideoPlay /></el-icon>
                  </el-button>
                  <span class="title highlightable" @click="toSongDetail(item.id)" v-html="highlight(item.title)"></span>
                  
                  <span class="artist"> - 
                     <template v-if="Array.isArray(item.artistName)">
                        <span v-for="(name, index) in item.artistName" :key="index">
                           <span class="link-text" @click.stop="toArtistDetail(item.artistId[index])">{{ name }}</span>
                           <span v-if="index < item.artistName.length - 1"> / </span>
                        </span>
                     </template>
                     <template v-else>
                        <span class="link-text" @click.stop="toArtistDetail(item.artistId)">{{ item.artistName }}</span>
                     </template>
                  </span>
                  <span class="album">《<span class="link-text" @click="toAlbumDetail(item.albumId)">{{ item.albumName }}</span>》</span>
                </div>
                <div 
                  class="lyric-content" 
                  :class="{ 'is-expanded': item.expanded }"
                  v-html="highlightLyrics(item.lyrics)"
                ></div>
                <div class="expand-toggle" @click="item.expanded = !item.expanded">
                  <span>{{ item.expanded ? '收起' : '展开' }}</span>
                  <el-icon :class="{ 'rotate': item.expanded }"><ArrowDown /></el-icon>
                </div>
              </div>
            </template>
            <el-empty v-else description="暂无相关歌词" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="歌单" name="playlists">
          <div class="playlist-table" v-loading="loading">
            <template v-if="results.playlists.length > 0">
              <el-table :data="results.playlists" stripe @row-click="row => toPlaylistDetail(row.id)">
                <el-table-column width="80">
                  <template #default="{ row }">
                    <img :src="row.cover || defaultCover" class="mini-cover" />
                  </template>
                </el-table-column>
                <el-table-column label="歌单名称" min-width="300">
                  <template #default="{ row }">
                    <span class="link-text highlightable" @click.stop="toPlaylistDetail(row.id)" v-html="highlight(row.title)"></span>
                  </template>
                </el-table-column>
                <el-table-column prop="songCount" label="曲目数" width="100" align="center">
                   <template #default="{ row }">{{ row.playCount || 0 }}首</template>
                </el-table-column>
                <el-table-column label="创建者" width="200">
                  <template #default="{ row }">
                    <span class="creator-link link-text" @click.stop="toUserDetail(row.userId)">
                       by <span v-html="highlight(row.userName || '未知用户')"></span>
                    </span>
                  </template>
                </el-table-column>
              </el-table>
            </template>
            <el-empty v-else description="暂无相关歌单" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="用户" name="users">
          <div class="user-list" v-loading="loading">
             <template v-if="results.users.length > 0">
              <div v-for="item in results.users" :key="item.id" class="user-item">
                <el-avatar :size="60" :src="item.avatar || defaultUser" @click="toUserDetail(item.id)" style="cursor:pointer"/>
                <div class="info">
                  <div class="top-row">
                    <span class="nickname highlightable" @click="toUserDetail(item.id)" v-html="highlight(item.nickname)"></span>
                    <el-icon v-if="item.gender === 1" color="#3da6e2"><Male /></el-icon>
                    <el-icon v-else-if="item.gender === 0" color="#e64c66"><Female /></el-icon>
                    <el-icon v-else color="#999"><Lock /></el-icon>
                  </div>
                  <p class="signature highlightable" v-html="highlight(item.signature || '暂无介绍')"></p>
                </div>
                <div class="actions">
                   <el-button size="small" round>关注</el-button>
                </div>
              </div>
            </template>
            <el-empty v-else description="暂无相关用户" />
          </div>
        </el-tab-pane>
      </el-tabs>
      
      <div class="pagination-wrap" v-if="total > 0">
        <el-pagination
          v-model:current-page="currentPage"
          background
          layout="prev, pager, next"
          :total="total"
          :page-size="pageSize"
          @current-change="handlePageChange"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
// Script 部分保持不变
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { VideoPlay, ArrowDown, User, Male, Female } from '@element-plus/icons-vue'
import { searchAll } from '@/api/modules/client'
import { usePlayerStore } from '@/store/playerStore'

const route = useRoute()
const router = useRouter()
const playerStore = usePlayerStore()

const defaultCover = new URL('@/assets/images/default_cover.png', import.meta.url).href
const defaultUser = new URL('@/assets/images/user_avatar.png', import.meta.url).href

const activeTab = ref('songs')
const loading = ref(false)
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(20)
const results = ref({ songs: [], artists: [], albums: [], lyrics: [], playlists: [], users: [] })

const typeNameMap = {
  songs: '单曲', artists: '歌手', albums: '专辑', lyrics: '歌词', playlists: '歌单', users: '用户'
}
const currentTypeName = computed(() => typeNameMap[activeTab.value])

// --- 数据获取 ---
const fetchResults = async () => {
  const q = route.query.q
  if (!q) return
  
  loading.value = true
  try {
    const res = await searchAll({
      keyword: q,
      type: activeTab.value,
      page: currentPage.value,
      size: pageSize.value
    })
    
    if (res.code === 200) {
      let data = res.data.records || []
      // 歌词特殊处理
      if (activeTab.value === 'lyrics') {
        data = data.map(item => ({ ...item, expanded: false }))
      }

      results.value[activeTab.value] = data
      total.value = res.data.total || 0
    } else {
      results.value[activeTab.value] = []
      total.value = 0
    }
  } catch (error) {
    console.error("Search failed", error)
    results.value[activeTab.value] = []
  } finally {
    loading.value = false
  }
}

const handleTabChange = () => {
  currentPage.value = 1
  fetchResults()
}

const handlePageChange = (p) => {
  currentPage.value = p
  fetchResults()
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

const playSong = (song) => {
  playerStore.playSong(song)
  playerStore.addToQueue(song)
}

const toSongDetail = (id) => id && router.push(`/song/${id}`)
const toArtistDetail = (id) => id && router.push(`/artist/${id}`)
const toAlbumDetail = (id) => id && router.push(`/album/${id}`)
const toPlaylistDetail = (id) => id && router.push(`/playlist/${id}`)
const toUserDetail = (id) => id && router.push(`/user/home/${id}`)

const getSimpleArtistName = (name) => (Array.isArray(name) ? name.join(' / ') : name)

const formatTime = (t) => {
  if (!t) return '00:00'
  const m = Math.floor(t / 60).toString().padStart(2, '0')
  const s = Math.floor(t % 60).toString().padStart(2, '0')
  return `${m}:${s}`
}

const highlight = (text) => {
  if (!text) return ''
  const keyword = route.query.q
  if (!keyword) return text
  const reg = new RegExp(`(${keyword.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')})`, 'gi')
  return text.toString().replace(reg, '<span class="highlight-text">$1</span>')
}

const highlightLyrics = (text) => {
  if (!text) return '暂无歌词内容'
  const highlighted = highlight(text)
  return highlighted
}

watch(() => route.query.q, (newVal) => {
  if (newVal) {
    currentPage.value = 1
    fetchResults()
  }
})

onMounted(fetchResults)
</script>

<style scoped lang="scss">
/* 样式保持大部分不变，重点修改 artist-grid 部分 */
.search-page {
  background: #f5f5f5;
  min-height: calc(100vh - 70px);
  padding-bottom: 40px;
}

.search-container {
  max-width: 980px;
  margin: 0 auto;
  background: #fff;
  border: 1px solid #d3d3d3;
  border-width: 0 1px;
  padding: 40px;
  min-height: 700px;
}

.search-summary {
  margin-bottom: 25px;
  color: #666;
  font-size: 13px;
  .count { 
    color: #c20c0c; 
    font-weight: bold; 
    margin: 0 4px; 
    font-family: Arial, Helvetica, sans-serif;
  }
}

.custom-tabs {
  :deep(.el-tabs__header) {
    margin: 0 0 20px 0;
    background: #f8f8f8;
    border: 1px solid #ccc;
    border-bottom: none;
    border-top: 2px solid #c20c0c;
    border-radius: 2px 2px 0 0;
  }
  :deep(.el-tabs__nav-wrap::after) { display: none; }
  :deep(.el-tabs__active-bar) { display: none; }
  :deep(.el-tabs__item) {
    height: 39px;
    line-height: 39px;
    padding: 0 25px !important;
    border-right: 1px solid #e1e1e1;
    color: #333;
    font-size: 14px;
    transition: background 0.2s;
    
    &.is-active {
      background: #fff;
      border-bottom: 1px solid #fff;
      margin-bottom: -1px;
      font-weight: bold;
    }
    &:hover:not(.is-active) {
      background: #f0f0f0;
    }
  }
  :deep(.el-tabs__content) {
    overflow: visible; 
  }
}

.link-text {
  cursor: pointer;
  color: #333;
  &:hover {
    text-decoration: underline;
    color: #0c73c2;
  }
}
.song-title {
  color: #0c73c2;
  cursor: pointer;
  &:hover { text-decoration: underline; }
}
.song-alias {
  color: #aeaeae;
  margin-left: 5px;
}
.divider {
  margin: 0 3px;
  color: #666;
}
:deep(.highlight-text) {
  color: #c20c0c !important;
  font-weight: normal;
}

.play-btn {
  font-size: 18px; 
  color: #b2b2b2; 
  cursor: pointer;
  &:hover { color: #666; }
}
.index-num {
  color: #999;
  font-size: 13px;
}

/* --- Tab 内容: 歌手 --- */
.artist-grid {
  display: grid; 
  grid-template-columns: repeat(5, 1fr); 
  gap: 25px; 
  padding: 10px 0;
  
  .artist-card {
    cursor: pointer;
    /* 让卡片内容居中 */
    display: flex;
    flex-direction: column;
    align-items: center;

    &:hover {
      .cover-box .mask { background: rgba(0,0,0,0.1); }
      .name { text-decoration: underline; color: #0c73c2; }
    }
    
    .cover-box { 
      position: relative;
      border: 1px solid #eee; 
      line-height: 0;
      
      /* 🔥 关键修复：指定宽度或使用 inline-block */
      /* 方案1：固定宽度 */
      width: 130px; 
      height: 130px;
      /* 方案2 (备选)：display: inline-block; 但需要确保父级不拉伸 */

      .mask {
        position: absolute; top:0; left:0; width:100%; height:100%;
        transition: background 0.2s;
      }
    }
    .name-row {
      margin-top: 8px;
      display: flex;
      justify-content: space-between;
      align-items: center;
      width: 100%; /* 确保名字行占满卡片宽度或跟随头像宽度 */
      max-width: 130px; /* 限制名字行宽度与头像一致 */
    }
    .name { 
      font-size: 14px; 
      color: #333;
      white-space: nowrap; 
      overflow: hidden; 
      text-overflow: ellipsis; 
    }
    .user-icon {
      color: #c20c0c;
      font-size: 14px;
      border: 1px solid #c20c0c;
      border-radius: 50%;
      padding: 1px;
    }
  }
}

/* --- Tab 内容: 专辑 --- */
.album-grid {
  display: grid; 
  grid-template-columns: repeat(5, 1fr); 
  gap: 30px 20px; 
  padding: 10px 0;

  .album-card {
    width: 153px;
    
    .album-cover {
      position: relative; 
      width: 130px; 
      height: 130px;
      cursor: pointer;
      &:hover {
        .play-icon { display: flex; }
      }
      
      img { width: 100%; height: 100%; object-fit: cover; border: 1px solid #d5d5d5; }
      
      .mask {
        position: absolute; 
        top: 0; 
        left: 0; 
        width: 153px; 
        height: 130px;
        background: url('https://s2.music.126.net/style/web2/img/coverall.png?0151f1583863484f2203716616428c5a') no-repeat 0 -845px;
        pointer-events: none; 
      }

      .play-icon {
        position: absolute;
        right: 10px;
        bottom: 10px;
        width: 28px;
        height: 28px;
        background: rgba(0,0,0,0.5);
        border-radius: 50%;
        color: #fff;
        display: none;
        align-items: center;
        justify-content: center;
        font-size: 16px;
        border: 2px solid #fff;
      }
    }

    .name { 
      margin-top: 8px; 
      font-size: 14px; 
      overflow: hidden; 
      text-overflow: ellipsis; 
      white-space: nowrap;
      width: 140px;
    }
    .artist { 
      font-size: 12px; 
      color: #666; 
      margin-top: 3px;
      /* cursor: pointer; */ /* 移除整行点击 */
      width: 140px;
      overflow: hidden; 
      text-overflow: ellipsis; 
      white-space: nowrap;
      /* &:hover { text-decoration: underline; color: #333; } */
    }
  }
}

/* 歌词、歌单、用户样式保持不变 */
.lyric-item {
  padding: 20px 0;
  border-bottom: 1px solid #e1e1e1;

  .song-info {
    margin-bottom: 12px; 
    display: flex; 
    align-items: center; 
    gap: 8px;
    font-size: 14px;
    
    .title { color: #0c73c2; cursor: pointer; &:hover { text-decoration: underline; } }
    .artist, .album { color: #666; font-size: 12px; }
  }

  .lyric-content {
    padding-left: 40px;
    color: #666;
    font-size: 13px;
    line-height: 24px;
    white-space: pre-wrap;
    
    display: -webkit-box;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 4; 
    overflow: hidden;
    transition: all 0.3s ease;

    &.is-expanded {
      -webkit-line-clamp: unset; 
      display: block; 
    }
  }

  .expand-toggle {
    margin-top: 8px;
    margin-left: 40px;
    font-size: 12px;
    color: #999;
    cursor: pointer;
    display: flex;
    align-items: center;
    gap: 2px;
    width: fit-content;

    &:hover { text-decoration: underline; color: #666; }

    .el-icon {
      transition: transform 0.3s ease;
      &.rotate { transform: rotate(180deg); }
    }
  }
}

.playlist-table {
  .mini-cover {
    width: 50px; height: 50px; 
    border: 1px solid #e5e5e5; 
    object-fit: cover;
    display: block;
  }
  .creator-link {
    font-size: 12px;
    color: #666;
  }
}

.user-item {
  display: flex; 
  padding: 15px 0; 
  border-bottom: 1px dotted #ddd;
  &:hover { background: #f9f9f9; }

  .info { 
    flex: 1; 
    margin-left: 15px; 
    display: flex;
    flex-direction: column;
    justify-content: center;
  }
  
  .top-row {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 6px;
  }
  
  .nickname { 
    font-weight: bold; 
    font-size: 14px; 
    color: #333; 
    cursor: pointer;
    &:hover { text-decoration: underline; color: #0c73c2; }
  }
  
  .signature { 
    font-size: 12px; 
    color: #999; 
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    max-width: 600px;
  }
  
  .actions {
    display: flex;
    align-items: center;
    padding-right: 20px;
  }
}

.pagination-wrap { 
  display: flex; 
  justify-content: center; 
  margin-top: 40px; 
}
</style>