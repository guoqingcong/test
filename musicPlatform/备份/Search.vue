<template>
  <div class="search-page">
    <div class="search-header">
      <h2>
        搜索：<span class="keyword">"{{ keyword }}"</span>
      </h2>
      <div class="result-count">找到 {{ songList.length }} 首单曲</div>
    </div>

    <div class="result-list" v-loading="loading">
      <el-table
        :data="songList"
        stripe
        style="width: 100%"
        @row-dblclick="playSong"
      >
        <el-table-column width="60" align="center">
          <template #default="scope">
            <span class="index-num">{{ scope.$index + 1 }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="80">
          <template #default="{ row }">
            <el-button link @click="playSong(row)"
              ><el-icon size="18"><VideoPlay /></el-icon
            ></el-button>
            <el-button link
              ><el-icon size="18"><Plus /></el-icon
            ></el-button>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="音乐标题" min-width="200">
          <template #default="{ row }">
            <span class="song-link" @click="$router.push(`/song/${row.id}`)">{{
              row.title
            }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="artistName" label="歌手" width="200">
          <template #default="{ row }">{{
            getArtistName(row.artistName)
          }}</template>
        </el-table-column>
        <el-table-column prop="albumName" label="专辑" width="200" />
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { VideoPlay, Plus } from '@element-plus/icons-vue'
import { usePlayerStore } from '@/store/playerStore'
import request from '@/utils/request' // 确保有 request

const route = useRoute()
const playerStore = usePlayerStore()
const keyword = ref('')
const songList = ref([])
const loading = ref(false)

// 执行搜索
const doSearch = async (val) => {
  if (!val) return
  keyword.value = val
  loading.value = true
  try {
    // 调用后端接口 (baseURL 已是 /api，无需再加前缀)
    const res = await request.get('/api/client/song', {
      params: { keyword: val, status: 1 },
    })
    songList.value = res.data.records // 假设返回分页结构
  } finally {
    loading.value = false
  }
}

const playSong = (song) => {
  playerStore.playSong(song)
}

const getArtistName = (name) => (Array.isArray(name) ? name.join(' / ') : name)

// 监听路由参数变化 (例如在搜索页再次搜索)
watch(
  () => route.query.q,
  (newVal) => {
    doSearch(newVal)
  }
)

onMounted(() => {
  doSearch(route.query.q)
})
</script>

<style scoped>
.search-page {
  max-width: 980px;
  margin: 0 auto;
  background: #fff;
  border: 1px solid #d3d3d3;
  padding: 40px;
  min-height: 600px;
}
.search-header {
  margin-bottom: 20px;
}
.keyword {
  color: #0c73c2;
}
.result-count {
  font-size: 12px;
  color: #999;
  margin-top: 5px;
}
.song-link {
  color: #333;
  cursor: pointer;
}
.song-link:hover {
  text-decoration: underline;
}
.index-num {
  color: #999;
  font-size: 13px;
}
</style>
