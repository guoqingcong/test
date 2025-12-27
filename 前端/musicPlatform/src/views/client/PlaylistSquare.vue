<template>
  <div class="playlist-square">
    <!-- 顶部筛选栏 -->
    <div class="header-bar">
      <div class="left-area">
        <el-popover
          placement="bottom-start"
          :width="720"
          trigger="click"
          popper-class="category-popover"
        >
          <template #reference>
            <el-button class="select-btn" round>
              {{ currentTag }}
              <el-icon class="el-icon--right"><ArrowRight /></el-icon>
            </el-button>
          </template>

          <div class="category-box">
            <div class="all-btn-wrap">
              <el-button
                :type="
                  Object.keys(selectedTags).length === 0 ? 'primary' : 'default'
                "
                size="small"
                @click="resetAll"
              >
                全部风格</el-button
              >
            </div>
            <div class="cat-list">
              <div
                v-for="(cat, index) in categories"
                :key="index"
                class="cat-row"
              >
                <div class="cat-name">
                  <el-icon class="cat-icon"
                    ><component :is="getIcon(cat.name)"
                  /></el-icon>
                  {{ cat.name }}
                </div>
                <div class="cat-tags">
                  <span
            v-for="tag in cat.tags"
            :key="tag"
            class="tag-item"
            :class="{ active: isTagActive(cat.name, tag) }" 
            @click="selectTag(cat.name, tag)"
          >
                    {{ tag }}
                  </span>
                </div>
              </div>
            </div>
          </div>
        </el-popover>

        <!-- <div class="hot-tags">
          <span class="tag-label">热门标签:</span>
          <span class="hot-tag" @click="selectTag('语种', '华语')">华语</span>
          <span class="hot-tag" @click="selectTag('风格', '流行')">流行</span>
          <span class="hot-tag" @click="selectTag('风格', '摇滚')">摇滚</span>
          <span class="hot-tag" @click="selectTag('风格', '民谣')">民谣</span>
          <span class="hot-tag" @click="selectTag('风格', '电子')">电子</span>
        </div> -->
      </div>

     <div class="right-area">
  <el-button 
    :type="currentSort === 'hot' ? 'danger' : 'default'"
    :plain="currentSort !== 'hot'"
    size="small" 
    round 
    class="hot-btn"
    @click="toggleHot"
  >
    热门
  </el-button>
</div>
    </div>

    <!-- 歌单网格 -->
    <div class="playlist-grid" v-loading="loading" v-if="playlists.length > 0">
      <div
        v-for="item in playlists"
        :key="item.id"
        class="playlist-card"
        @click="toDetail(item.id)"
      >
        <div class="cover-box">
          <img :src="item.cover || 'default_cover.png'" loading="lazy" />

          <!-- 顶部播放量遮罩 -->
          <div class="play-count-mask">
            <el-icon><Headset /></el-icon>
            <span>{{ formatCount(item.playCount || 0) }}</span>
          </div>

          <!-- 底部 hover 播放按钮 -->
          <div class="hover-play-btn">
            <el-icon><VideoPlay /></el-icon>
          </div>
        </div>

        <div class="card-title" :title="item.title">{{ item.title }}</div>

        <div class="card-creator" v-if="item.userName">
          by {{ item.userName }}
        </div>
      </div>
    </div>

    <div 
      class="no-data-box" 
      v-else-if="!loading && playlists.length === 0"
    >
      <el-empty description="哎呀，没有找到符合条件的歌单...">
        <template #default>
            <p class="sub-tip">试试减少几个筛选标签，或者点击“全部风格”看看</p>
            <el-button type="primary" @click="resetAll">清除所有筛选</el-button>
        </template>
      </el-empty>
    </div>

    <!-- 分页 -->
    <div class="pagination-container">
      <el-pagination
        background
        layout="prev, pager, next"
        :total="total"
        :page-size="20"
        @current-change="handlePageChange"
      />
    </div>
  </div>


  <div class="selected-tags-display" v-if="Object.keys(selectedTags).length > 0">
     <el-tag 
        v-for="(val, key) in selectedTags" 
        :key="key" 
        closable 
        @close="selectTag(key, val)"
        style="margin-right: 8px;"
     >
       {{ key }}: {{ val }}
     </el-tag>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import {
  ArrowRight,
  Headset,
  VideoPlay,
  Grid,
  Monitor,
  Coffee,
  Help,
  MagicStick,
} from '@element-plus/icons-vue'
import { PLAYLIST_CATEGORIES } from '@/utils/constants'
import request from '@/utils/request'

const selectedTags = ref({})
const playlists = ref([])
const router = useRouter()
const categories = PLAYLIST_CATEGORIES
const currentTag = ref('全部')
const loading = ref(false)
const total = ref(0)
const currentPage = ref(1)

const getIcon = (name) => {
  const map = {
    语种: 'Grid',
    风格: 'Monitor',
    场景: 'Coffee',
    情感: 'Help',
    主题: 'MagicStick',
  }
  return map[name] || 'Grid'
}

// 🔥 1. 新增排序状态
// 'latest' = 最新 (默认), 'hot' = 热门
const currentSort = ref('latest') 

// 🔥 2. 切换热门的方法
const toggleHot = () => {
  if (currentSort.value === 'hot') {
    currentSort.value = 'latest' // 取消热门，回退到最新
  } else {
    currentSort.value = 'hot'    // 切换到热门
  }
  
  currentPage.value = 1 // 切页码
  loadData() // 重新加载
}
// 🔥 5. 发送请求
const loadData = async () => {
  loading.value = true
  try {
    // 将对象转为 JSON 字符串发送
    const paramsJson = JSON.stringify(selectedTags.value)

    const res = await request.get('/api/client/playlist/list', {
      params: {
        page: currentPage.value,
        size: 20,
        params: paramsJson === '{}' ? '' : paramsJson, // 如果是空对象就不传
        sort: currentSort.value,
      },
    })
    if (res.code === 200) {
      playlists.value = res.data.records
      total.value = res.data.total
    }
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

// 标签选择逻辑 (同类互斥，点击已选则取消)
const selectTag = (categoryName, tag) => {
  // 如果当前点击的标签已经是选中状态 -> 取消选中 (删除该 key)
  if (selectedTags.value[categoryName] === tag) {
    delete selectedTags.value[categoryName]
  } else {
    // 否则 -> 选中该标签 (覆盖同分类下的旧标签)
    selectedTags.value[categoryName] = tag
  }

  // 重置页码并重新加载
  currentPage.value = 1
  loadData()
}

// 全部重置逻辑 (对应“全部风格”按钮)
const resetAll = () => {
  selectedTags.value = {} // 清空对象
  currentPage.value = 1
  loadData()
}

//  判断标签是否高亮
const isTagActive = (categoryName, tag) => {
  return selectedTags.value[categoryName] === tag
}

const handlePageChange = (page) => {
  currentPage.value = page
  loadData()
}

// 跳转到歌单详情页
// 这里会跳转到 /playlist/:id，请确保路由配置指向 src/views/PlaylistDetail.vue
const toDetail = (id) => {
  router.push(`/playlist/${id}`)
}

const formatCount = (num) => {
  if (num > 100000000) return (num / 100000000).toFixed(1) + '亿'
  if (num > 10000) return (num / 10000).toFixed(1) + '万'
  return num
}

onMounted(loadData)
</script>

<style scoped>
.playlist-square {
  max-width: 1100px;
  margin: 0 auto;
  padding: 30px 20px;
}

/* 头部筛选栏 */
.header-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  background: #fff;
  padding: 15px 20px;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.03); /* 轻微阴影 */
  border: 1px solid #ebeef5;
}

.left-area {
  display: flex;
  align-items: center;
  gap: 20px;
}

.select-btn {
  font-size: 14px;
  padding: 8px 15px;
  border-color: #dcdfe6;
}
.select-btn:hover {
  color: #c20c0c;
  border-color: #c20c0c;
  background-color: #fff;
}

.hot-tags {
  font-size: 12px;
  color: #666;
}
.tag-label {
  margin-right: 10px;
}
.hot-tag {
  margin: 0 10px;
  cursor: pointer;
  color: #666;
}
.hot-tag:hover {
  color: #c20c0c;
  text-decoration: underline;
}

.hot-btn {
  background-color: #e19494;
  border-color: #c20c0c;
}

/* 歌单网格 */
.playlist-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr); /* 5列 */
  gap: 25px 20px; /* 行间距25，列间距20 */
}

/* 响应式：屏幕窄时变4列 */
@media (max-width: 1100px) {
  .playlist-grid {
    grid-template-columns: repeat(4, 1fr);
  }
}

.playlist-card {
  cursor: pointer;
  width: 100%;
}

.cover-box {
  position: relative;
  width: 100%;
  aspect-ratio: 1 / 1; /* 保持正方形 */
  border-radius: 6px;
  overflow: hidden;
  border: 1px solid #eee;
  margin-bottom: 8px;
}

.cover-box img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.3s;
}

/* 悬浮放大效果 */
.cover-box:hover img {
  transform: scale(1.05);
}

/* 播放量遮罩 */
.play-count-mask {
  position: absolute;
  top: 0;
  right: 0;
  width: 100%;
  height: 27px;
  background: linear-gradient(to left, rgba(0, 0, 0, 0.4), transparent);
  color: #fff;
  font-size: 12px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  padding-right: 8px;
  gap: 3px;
  pointer-events: none;
}

/* 悬浮播放按钮 */
.hover-play-btn {
  position: absolute;
  bottom: 10px;
  right: 10px;
  width: 32px;
  height: 32px;
  background: rgba(255, 255, 255, 0.9);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #c20c0c;
  font-size: 18px;
  opacity: 0;
  transition: all 0.3s;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.2);
}

.cover-box:hover .hover-play-btn {
  opacity: 1;
}
.hover-play-btn:hover {
  background: #c20c0c;
  color: #fff;
}

.card-title {
  font-size: 14px;
  color: #333;
  line-height: 1.4;
  margin-bottom: 4px;
  /* 2行省略 */
  display: -webkit-box;
  -webkit-box-orient: vertical;
  line-clamp: 2;
  overflow: hidden;
}
.card-title:hover {
  color: #000;
  text-decoration: underline;
}

.card-creator {
  font-size: 12px;
  color: #999;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  /* 单行显示 */
  display: flex;
  align-items: center;
}

/* 分页 */
.pagination-container {
  margin-top: 40px;
  display: flex;
  justify-content: center;
  padding-bottom: 40px;
}
</style>

<style>
/* Popover 全局样式覆盖 */
.category-popover {
  padding: 0 !important;
}
.category-box {
  padding: 20px;
}
.all-btn-wrap {
  border-bottom: 1px solid #eee;
  padding-bottom: 15px;
  margin-bottom: 15px;
}
.tag-btn.el-button--primary {
  background-color: #c20c0c;
  border-color: #c20c0c;
}
.cat-row {
  display: flex;
  margin-bottom: 24px;
}
.cat-row:last-child {
  margin-bottom: 0;
}
.cat-name {
  width: 90px;
  color: #cfcfcf;
  font-size: 14px;
  display: flex;
  align-items: flex-start;
  gap: 8px;
  font-weight: bold;
}
.cat-icon {
  font-size: 20px;
  margin-top: 2px;
}
.cat-tags {
  flex: 1;
  display: flex;
  flex-wrap: wrap;
  gap: 15px;
  line-height: 24px;
  border-left: 1px solid #eee;
  padding-left: 20px;
}
.tag-item {
  font-size: 12px;
  color: #333;
  cursor: pointer;
  padding: 0 8px;
}
.tag-item:hover {
  color: #c20c0c;
  text-decoration: underline;
}
.tag-item.active {
  background: #fcebeb;
  color: #c20c0c;
  border-radius: 2px;
  text-decoration: none;
}

/* 未匹配到歌单 */
.no-data-box {
  padding: 60px 0;
  display: flex;
  justify-content: center;
  align-items: center;
  width: 100%;
}
.sub-tip {
    font-size: 13px;
    color: #999;
    margin-bottom: 20px;
}
</style>
