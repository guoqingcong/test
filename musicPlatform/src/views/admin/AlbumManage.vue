<template>
  <div class="admin-page">
    <div class="toolbar">
      <div class="filters">
        <el-input
          v-model="query.keyword"
          placeholder="专辑名称"
          class="search-input"
          clearable
          @clear="fetchData"
          @keyup.enter="fetchData"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button type="primary" @click="fetchData">查询</el-button>
      </div>
      <div class="actions">
        <el-button type="primary" @click="handleOpenDialog()">
          <el-icon><Plus /></el-icon> 新增专辑
        </el-button>
      </div>
    </div>

    <el-table :data="tableData" v-loading="loading" border stripe>
      <el-table-column label="封面" width="80">
        <template #default="{ row }">
          <el-image
            :src="row.cover || defaultCover"
            style="width: 50px; height: 50px; border-radius: 4px"
            fit="cover"
          />
        </template>
      </el-table-column>
      <el-table-column prop="name" label="专辑名称" min-width="150" show-overflow-tooltip />
      <el-table-column label="关联歌手" min-width="150">
        <template #default="{ row }">
          <el-tag v-for="name in row.artistName" :key="name" size="small" style="margin-right: 5px">
            {{ name }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="releaseDate" label="发行日期" width="120" />
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="handleOpenDialog(row)">编辑</el-button>
          <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination">
      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="fetchData"
      />
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑专辑' : '新增专辑'"
      width="550px"
    >
      <el-form :model="form" label-width="100px">
        <el-form-item label="专辑名称" required>
          <el-input v-model="form.name" placeholder="请输入专辑名" />
        </el-form-item>
        
        <el-form-item label="关联歌手">
  <el-select
    v-model="form.artistId"
    multiple
    filterable
    remote
    reserve-keyword
    placeholder="点击选择歌手"
    :remote-method="handleArtistSearch"
    :loading="artistLoading"
    @visible-change="handleArtistVisibleChange" 
    style="width: 100%"
  >
    <el-option
      v-for="item in artistOptions"
      :key="item.id"
      :label="item.name"
      :value="item.id"
    >
      <div class="rich-option-item">
        <el-avatar :size="24" :src="item.avatar || defaultAvatar" />
        <div class="info">
          <span class="name">{{ item.name }}</span>
          <span class="id">ID: {{ item.id }}</span>
        </div>
      </div>
    </el-option>
  </el-select>
</el-form-item>

        <el-form-item label="发行日期">
          <el-date-picker
            v-model="form.releaseDate"
            type="date"
            placeholder="选择日期"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item label="专辑封面">
          <el-upload
            class="avatar-uploader"
            action="#"
            :auto-upload="false"
            :show-file-list="false"
            :on-change="handleCoverChange"
          >
            <img v-if="previewCover || form.cover" :src="previewCover || form.cover" class="avatar" />
            <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
          </el-upload>
        </el-form-item>

        <el-form-item label="专辑介绍">
          <el-input v-model="form.description" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Search, Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAlbumList, searchAlbums, searchArtists, uploadFile } from '@/api/modules/admin' // 需确保API已定义
import axios from 'axios'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const dialogVisible = ref(false)
const artistLoading = ref(false)
const artistOptions = ref([])
const previewCover = ref('')
const coverFile = ref(null)
const defaultCover = 'https://p2.music.126.net/VnZiScyynqeG9sELnm1YTw==/109951165152000523.jpg'

const query = reactive({
  keyword: '',
  page: 1,
  size: 10
})

const form = reactive({
  id: null,
  name: '',
  artistId: [], // 对应后端的 List<Long> JSON 字段
  cover: '',
  releaseDate: '',
  description: ''
})

// 当下拉框显示状态改变时触发
const handleArtistVisibleChange = (visible) => {
  // visible 为 true 表示下拉框打开
  if (visible && artistOptions.value.length === 0) {
    handleArtistSearch(''); // 主动触发一次空搜索，加载默认列表
  }
}

const handleArtistSearch = async (query) => {
  artistLoading.value = true;
  try {
    // 调用 API，此时 query 可能为空字符串
    const res = await searchArtists(query); 
    artistOptions.value = res.data;
  } finally {
    artistLoading.value = false;
  }
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await getAlbumList(query)
    tableData.value = res.data.records || [] 
    total.value = res.data.total || 0
  } finally {
    loading.value = false
  }
}

// const handleArtistSearch = async (val) => {
//   if (!val) return
//   artistLoading.value = true
//   try {
//     const res = await searchArtists(val)
//     artistOptions.value = res.data
//   } finally {
//     artistLoading.value = false
//   }
// }

const handleCoverChange = (file) => {
  coverFile.value = file.raw
  previewCover.value = URL.createObjectURL(file.raw)
}

const handleOpenDialog = (row = null) => {
  Object.assign(form, {
    id: null, name: '', artistId: [], cover: '', releaseDate: '', description: ''
  })
  previewCover.value = ''
  if (row) {
    Object.assign(form, row)
    // 如果有歌手信息，预填充选项以便显示名字
    if (row.artistId && row.artistName) {
        artistOptions.value = row.artistId.map((id, index) => ({
            id: id,
            name: row.artistName[index]
        }))
    }
  }
  dialogVisible.value = true
}

const submitForm = async () => {
  if (!form.name) return ElMessage.warning('名称必填')
  
  try {
    // 1. 如果有新封面，先上传
    if (coverFile.value) {
      const res = await uploadFile(coverFile.value, 'album', 'system', form.name)
      form.cover = res.data.url || res.data
    }

    // 2. 提交数据 (封装为 JSON)
    const api = form.id ? axios.put : axios.post
    const url = '/api/admin/album'
    await api(url, form)
    
    ElMessage.success('保存成功')
    dialogVisible.value = false
    fetchData()
  } catch (err) {
    ElMessage.error('保存失败')
  }
}

const handleDelete = (row) => {
  ElMessageBox.confirm('删除专辑将解除与所有歌曲的关联，确定吗？', '警告', { 
    type: 'warning',
    confirmButtonText: '确定',
    cancelButtonText: '取消'
  }).then(async () => {
    try {
      const res = await axios.delete(`/api/admin/album/${row.id}`)
      
      // 🔥 关键修复：判断后端返回的业务 code
      // 假设你的 Result 对象成功码是 200
      if (res.data.code === 200) {
        ElMessage.success('删除成功')
        fetchData() // 刷新列表
      } else {
        // 如果后端报错（如刚才的 SQL 异常），进入这里
        ElMessage.error(res.data.message || '删除失败')
      }
    } catch (error) {
      // 请求本身失败（如网络、404、500未被捕获等）
      ElMessage.error('系统异常，请稍后再试')
    }
  })
}

onMounted(fetchData)
</script>

<style scoped>
.toolbar { display: flex; justify-content: space-between; margin-bottom: 20px; }
.filters { display: flex; gap: 10px; }
.search-input { width: 220px; }
.pagination { margin-top: 20px; display: flex; justify-content: flex-end; }
.avatar-uploader {
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
  cursor: pointer;
  width: 100px;
  height: 100px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.avatar { width: 100px; height: 100px; border-radius: 6px; object-fit: cover; }
.avatar-uploader-icon { font-size: 28px; color: #8c939d; }

/* 下拉框选项自定义样式 */
.artist-option-item {
  display: flex;
  align-items: center;
  width: 100%;
}

.left-info {
  display: flex;
  align-items: center;
  gap: 4px;
}

.artist-name {
  font-weight: bold;
  color: #333;
}

.artist-id {
  color: #b3b6be;
  font-size: 11px;
  margin-left: 2px;
}

/* 覆盖 Element Plus 默认样式，防止头像被撑大 */
:deep(.el-select-dropdown__item) {
  height: auto;
  line-height: 1.5;
  padding: 8px 12px;
}
.rich-option-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 4px 0;
}

.rich-option-item .info {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}

.rich-option-item .name {
  font-size: 14px;
  color: #333;
}

.rich-option-item .id {
  font-size: 11px;
  color: #999;
}

/* 修正 Element Plus 默认行高 */
:deep(.el-select-dropdown__item) {
  height: auto;
  line-height: normal;
}
</style>