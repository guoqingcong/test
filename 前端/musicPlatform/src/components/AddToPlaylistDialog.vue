<template>
  <el-dialog
    v-model="visible"
    title="收藏到歌单"
    width="400px"
    class="add-to-playlist-dialog"
    destroy-on-close
    append-to-body
  >
    <div 
      class="list-container" 
      v-loading="loading"
    >
      <!-- 新建项 -->
      <div class="list-item create-item" @click="handleCreate">
        <div class="cover-box create-icon">
          <el-icon><Plus /></el-icon>
        </div>
        <div class="info">新建歌单</div>
      </div>

      <!-- 歌单列表 -->
      <div 
        v-for="p in playlists" 
        :key="p.id" 
        class="list-item" 
        @click="handleSelect(p)"
      >
        <div class="cover-box">
          <!-- 增加图片加载失败的容错处理 -->
          <img 
            :src="p.cover || 'default_cover.png'" 
            class="cover" 
            @error="e => e.target.src = 'default_cover.png'"
          />
        </div>
        <div class="info">
          <div class="name">{{ p.title || p.name }}</div>
          <div class="count">{{ p.songCount || 0 }} 首</div>
        </div>
      </div>
    </div>
  </el-dialog>
</template>

<script setup>
import { ref } from 'vue'
import { Plus } from '@element-plus/icons-vue'
// 注意：请确保您的 API 导出名与此处一致，如果不一致请自行修改
import { getMyPlaylists, createPlaylist, addSongToPlaylist } from '@/api/modules/client'
import { ElMessage, ElMessageBox } from 'element-plus'

const visible = ref(false)
const loading = ref(false)
const playlists = ref([])
const targetSongIds = ref([])
const submitting = ref(false) // 新增：防止重复提交状态

// 对外暴露的方法：打开弹窗
const open = async (songIds) => {
  // 确保转为数组，兼容单个ID和ID数组
  targetSongIds.value = Array.isArray(songIds) ? songIds : [songIds]
  visible.value = true
  fetchList()
}

// 获取列表
const fetchList = async () => {
  loading.value = true
  try {
    const res = await getMyPlaylists()
    playlists.value = res.data || []
  } catch (e) {
    ElMessage.error('获取歌单列表失败')
  } finally {
    loading.value = false
  }
}

// 核心逻辑：添加到指定歌单
const addToPlaylist = async (playlistId, playlistTitle) => {
  if (submitting.value) return
  submitting.value = true
  
  try {
    // 假设您的 API 签名是 (playlistId, songIds)
    await addSongToPlaylist(playlistId, targetSongIds.value)
    
    ElMessage.success(`成功添加 ${targetSongIds.value.length} 首歌曲到：${playlistTitle}`)
    visible.value = false // 操作成功后关闭弹窗
  } catch (e) {
    console.error(e)
    const msg = e.msg || e.message || '收藏失败，可能歌曲已存在'
    ElMessage.error(msg)
  } finally {
    submitting.value = false
  }
}

// 点击现有歌单
const handleSelect = (playlist) => {
  addToPlaylist(playlist.id, playlist.title || playlist.name)
}

// 快捷新建 (保持原逻辑：只创建，不自动添加)
const handleCreate = () => {
  ElMessageBox.prompt('请输入新歌单标题', '新建歌单', {
    confirmButtonText: '创建',
    cancelButtonText: '取消',
    inputPattern: /\S/, // 非空校验
    inputErrorMessage: '歌单名不能为空'
  }).then(async ({ value }) => {
    try {
      loading.value = true // 显示加载中
      
      // 🔥 修复：将参数从对象 { name: value } 改为直接传字符串 value
      // 解决 "Cannot deserialize value of type java.lang.String from Object value" 错误
      const res = await createPlaylist(value) 
      
      if (res.code === 200) {
        ElMessage.success('创建成功')
        await fetchList() // 刷新列表，让用户自己选择
      } else {
        ElMessage.error(res.msg || '创建失败')
        loading.value = false
      }
    } catch (e) {
      ElMessage.error('创建歌单失败')
      loading.value = false
    }
  }).catch(() => {
    // 取消操作
  })
}

defineExpose({ open })
</script>

<style scoped>
.add-to-playlist-dialog :deep(.el-dialog__body) {
  padding: 10px 0;
}

.list-container { 
  max-height: 400px; 
  overflow-y: auto; 
  padding: 0 10px;
}

.list-item { 
  display: flex; 
  align-items: center; 
  padding: 10px; 
  cursor: pointer; 
  border-radius: 6px; 
  transition: background 0.2s; 
}

.list-item:hover { 
  background: #f5f7fa; 
}

/* 统一封面容器样式 */
.cover-box {
  width: 50px; 
  height: 50px; 
  margin-right: 12px;
  border-radius: 4px; 
  overflow: hidden;
  flex-shrink: 0;
  border: 1px solid #eee;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f9f9f9;
}

.cover { 
  width: 100%; 
  height: 100%; 
  object-fit: cover; 
}

.create-icon {
  color: #666;
  font-size: 20px;
  background: #fff;
  border: 1px dashed #ccc;
}

.info {
  flex: 1;
  overflow: hidden;
}

.info .name { 
  font-size: 14px; 
  color: #333; 
  margin-bottom: 4px; 
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.info .count { 
  font-size: 12px; 
  color: #999; 
}

.create-item .info { 
  color: #333; 
  font-weight: 500;
}
</style>