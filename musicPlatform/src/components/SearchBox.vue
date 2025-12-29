<template>
  <div class="search-container">
    <el-popover
      :visible="showSuggest"
      placement="bottom-start"
      :width="280"
      trigger="manual"
      popper-class="search-suggest-popper"
    >
      <template #reference>
        <el-input
          v-model="keyword"
          placeholder="音乐/歌手/歌单"
          :prefix-icon="Search"
          class="search-input"
          @input="onInput"
          @focus="onFocus"
          @blur="onBlur"
          @keyup.enter="goToSearch(keyword)"
        />
      </template>

      <div class="suggest-box" v-if="suggestData">
        <div class="suggest-header" @mousedown="goToSearch(keyword)">
          搜索“{{ keyword }}”相关内容 >
        </div>

<template v-for="(group, key) in suggestGroups" :key="key">
  <div class="suggest-group" v-if="suggestData[key] && suggestData[key].length > 0">
    <div class="group-title">
      <el-icon><component :is="group.icon" /></el-icon> 
      <span>{{ group.label }}</span>
    </div>
    <ul class="group-list">
      <li 
        v-for="item in suggestData[key]" 
        :key="item.id"
        @mousedown="handleSelect(item, key)"
      >
        <template v-if="key === 'songs'">
          <span v-html="highlight(item.title, keyword)"></span> -
          <span v-html="highlight(getArtistName(item.artistName), keyword)"></span>
        </template>
        <template v-else>
          <span v-html="highlight(item.name || item.title, keyword)"></span>
        </template>
      </li>
    </ul>
  </div>
</template>
      </div>
    </el-popover>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { Search, User } from '@element-plus/icons-vue'
import { debounce } from 'lodash'
import { getSearchSuggest } from '@/api/modules/client'
import { usePlayerStore } from '@/store/playerStore'

const router = useRouter()
const playerStore = usePlayerStore()
const keyword = ref('')
const showSuggest = ref(false)
const suggestData = ref(null)

const suggestGroups = {
  songs: { label: '单曲', icon: 'Music' },
  artists: { label: '歌手', icon: 'User' },
  albums: { label: '专辑', icon: 'Collection' },
  playlists: { label: '歌单', icon: 'List' }
}

const fetchSuggest = debounce(async (val) => {
  if (!val.trim()) {
    suggestData.value = null
    showSuggest.value = false
    return
  }
  try {
    const res = await getSearchSuggest(val)
    // 假设后端返回结构是 { code: 200, data: { songs: [], artists: [] } }
    if (res.code === 200) {
      suggestData.value = res.data
      // 只要有任一数据就显示
      showSuggest.value = !!(res.data.songs?.length || res.data.artists?.length)
    }
  } catch (err) {
    showSuggest.value = false
  }
}, 300)

const onInput = (val) => fetchSuggest(val)
const onFocus = () => {
  if (keyword.value && suggestData.value) showSuggest.value = true
}
const onBlur = () => {
  // 延迟关闭，确保 mousedown 事件能先于 blur 触发
  setTimeout(() => {
    showSuggest.value = false
  }, 200)
}

const goToSearch = (q) => {
  if (!q.trim()) return
  showSuggest.value = false
  router.push({ path: '/search', query: { q } })
}

const playSong = (song) => {
  playerStore.playSong(song)
  showSuggest.value = false
}

/**
 * 处理下拉搜索建议的选择点击
 * @param {Object} item 点击的数据项
 * @param {String} type 类型: 'songs', 'artists', 'albums', 'playlists'
 */
const handleSelect = (item, type) => {
  // 1. 关闭下拉建议框
  showSuggest.value = false
  
  // 2. 根据类型执行逻辑（目前统一跳转，但保留类型判断以便未来优化）
  switch (type) {
    case 'songs':
      console.log('选择歌曲:', item.title)
      // 未来优化：如果想点击直接播放，可以取消下面这行的注释
      // playerStore.playSong(item) 
      
      // 目前执行：跳转到歌曲详情页（或播放页）
      router.push(`/song/${item.id}`)
      break

    case 'artists':
      console.log('选择歌手:', item.name)
      router.push(`/artist/${item.id}`)
      break

    case 'albums':
      console.log('选择专辑:', item.name)
      router.push(`/album/${item.id}`)
      break

    case 'playlists':
      console.log('选择歌单:', item.title)
      router.push(`/playlist/${item.id}`)
      break

    default:
      // 如果是搜“xxx”相关用户等通用跳转
      router.push({ path: '/search', query: { q: item.name || item.title || keyword.value } })
      break
  }
}

const getArtistName = (name) => (Array.isArray(name) ? name.join('/') : name)

// 添加高亮函数
const highlight = (text, keyword) => {
  if (!keyword || !text) return text
  const escapeKeyword = keyword.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
  const reg = new RegExp(`(${escapeKeyword})`, 'gi')
  return text.replace(reg, '<span class="highlight">$1</span>')
}
</script>

<style lang="scss">
/* 注意：这里去掉了 scoped，或者使用全局样式，因为 ElPopover 渲染在 body 下 */
.search-suggest-popper {
  padding: 0 !important;
  border-radius: 4px !important;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15) !important;
}

.suggest-box {
  font-size: 12px;
  background: #fff;
  border: 1px solid #bebebe;
  border-radius: 4px;

  .suggest-header {
    padding: 10px;
    border-bottom: 1px solid #e2e2e2;
    color: #666;
    cursor: pointer;
    &:hover {
      background: #f2f2f2;
    }
  }

  .suggest-group {
    display: flex;
    border-bottom: 1px solid #e2e2e2;
    &:last-child {
      border-bottom: none;
    }

    .group-title {
      width: 65px;
      padding: 10px 0 0 10px;
      border-right: 1px solid #e2e2e2;
      background: #f9f9f9;
      color: #333;
      display: flex;
      flex-direction: column;
      align-items: center;
      .el-icon {
        font-size: 14px;
        margin-bottom: 2px;
      }
    }

    .group-list {
      flex: 1;
      list-style: none;
      padding: 6px 0;
      margin: 0;
      li {
        padding: 5px 12px;
        cursor: pointer;
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
        color: #333;
        &:hover {
          background: #e3e3e3;
        }
        .hl {
          color: #0c73c2;
        }
      }
      
    }
  }
}

.highlight {
  color: #0c73c2;
  font-weight: bold;
  font-style: normal;
}

.search-input {
  width: 200px; /* 匹配原 ClientLayout 的宽度 */
}

.search-input :deep(.el-input__wrapper) {
  border-radius: 20px;
  background-color: #fff; /* 搜索框内部为白色 */
  padding-left: 12px;
}

/* 确保图标颜色和文字大小适中 */
.search-input :deep(.el-input__inner) {
  font-size: 12px;
  height: 32px;
}

/* 1. 增加弹窗宽度以容纳更多内容 */
.search-suggest-popover {
  width: 300px !important; /* 稍微调宽一些 */
}

.group-list {
  flex: 1;
  list-style: none;
  padding: 5px 0;
  margin: 0;
  /* 关键：确保父级不会被子级宽度撑开 */
  overflow: hidden;
}

.group-list li {
  padding: 5px 10px;
  cursor: pointer;
  /* 关键：强制单行显示 */
  white-space: nowrap;
  /* 关键：溢出隐藏并显示省略号 */
  overflow: hidden;
  text-overflow: ellipsis;

  font-size: 12px;
  color: #333;
}

/* 针对内部歌手名字等辅助文字的颜色处理 */
.group-list li .artist-name {
  color: #999;
  margin-left: 5px;
}
</style>
