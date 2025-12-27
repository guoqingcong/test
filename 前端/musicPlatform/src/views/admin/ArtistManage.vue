<template>
  <div class="admin-page">
    <div class="toolbar">
      <div class="filters">
        <el-input
          v-model="query.name"
          placeholder="搜索歌手名称"
          class="search-input"
          clearable
          @clear="fetchData"
          @keyup.enter="fetchData"
        >
          <template #prefix
            ><el-icon><Search /></el-icon
          ></template>
        </el-input>
        <el-select
          v-model="query.region"
          placeholder="全部地区"
          clearable
          style="width: 120px"
          @change="fetchData"
        >
          <el-option label="华语" value="华语" />
          <el-option label="欧美" value="欧美" />
          <el-option label="日韩" value="日韩" />
          <el-option label="其他" value="其他" />
        </el-select>
        <el-button type="primary" @click="fetchData">查询</el-button>
      </div>

      <div class="actions">
        <el-dropdown
          split-button
          type="warning"
          @click="triggerImport"
          @command="handleCommand"
        >
          <el-icon><DocumentAdd /></el-icon> 批量导入
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="downloadTemplate"
                >下载导入模板</el-dropdown-item
              >
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <el-button
          type="danger"
          :disabled="!selection.length"
          @click="handleBatchDelete"
        >
          <el-icon><Delete /></el-icon> 批量删除
        </el-button>
        <el-button type="primary" plain @click="handleOpenDialog()">
          <el-icon><Plus /></el-icon> 新增歌手
        </el-button>

        <el-button type="success" plain @click="handleExport">
          <el-icon><Download /></el-icon> 导出歌手
        </el-button>
      </div>
      <input
        type="file"
        ref="fileInput"
        style="display: none"
        accept=".xlsx, .xls"
        @change="handleFileChange"
      />

      <transition name="el-fade-in-linear">
        <div v-if="importVisible" class="floating-progress">
          <div class="fp-header">
            <span>歌手导入中...</span>
            <el-icon
              v-if="importStatus !== ''"
              class="close-btn"
              @click="importVisible = false"
              ><Close
            /></el-icon>
          </div>
          <el-progress
            :percentage="importPercent"
            :status="importStatus"
            :stroke-width="10"
          />
          <div class="fp-text">{{ importText }}</div>
        </div>
      </transition>
    </div>

    <el-table
      :data="tableData"
      v-loading="loading"
      border
      stripe
      @selection-change="handleSelectionChange"
    >
      <el-table-column type="selection" width="50" />
      <el-table-column label="头像" width="90">
        <template #default="{ row }">
          <el-avatar
            :size="60"
            shape="square"
            :src="row.avatar || 'default_avatar.png'"
          />
        </template>
      </el-table-column>

      <el-table-column
        prop="name"
        label="歌手名称"
        width="180"
        font-weight="bold"
      />

      <el-table-column label="作品数" width="100" align="center" sortable prop="songCount">
        <template #default="{ row }">
          <el-tag effect="plain" type="info" round>
            {{ row.songCount }} 首
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column prop="region" label="地区" width="120">
        <template #default="{ row }">
          <el-tag effect="plain">{{ row.region || '未知' }}</el-tag>
        </template>
      </el-table-column>

      <el-table-column
        prop="description"
        label="简介"
        min-width="250"
        show-overflow-tooltip
      />

      <el-table-column prop="createTime" label="创建时间" width="180" />

      <el-table-column label="操作" min-width="180" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="handleOpenDialog(row)"
            >编辑</el-button
          >
          <el-button link type="danger" @click="handleDelete(row)"
            >删除</el-button
          >
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination">
      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="fetchData"
        @current-change="fetchData"
      />
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑歌手' : '新增歌手'"
      width="520px"
      @before-close="handleBeforeDialogClose"
      class="artist-dialog"
      :close-on-click-modal="false"
      :close-on-press-escape="false"
      destroy-on-close
    >
      <el-form :model="form" label-width="80px">
        <el-form-item label="歌手名称">
          <el-input v-model="form.name" placeholder="如：周杰伦" />
        </el-form-item>

        <el-form-item label="所属地区">
          <el-select
            v-model="form.region"
            placeholder="请选择地区"
            style="width: 100%"
          >
            <el-option label="华语" value="华语" />
            <el-option label="欧美" value="欧美" />
            <el-option label="日韩" value="日韩" />
            <el-option label="其他" value="其他" />
          </el-select>
        </el-form-item>

        <el-form-item label="歌手头像">
          <el-upload
            class="avatar-uploader"
            action="#"
            :auto-upload="false"
            :show-file-list="false"
            :on-change="handleAvatarChange"
            accept="image/jpeg,image/png,image/gif"
          >
            <img
              v-if="previewAvatar || form.avatar"
              :src="previewAvatar || form.avatar"
              class="avatar"
            />
            <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
          </el-upload>
        </el-form-item>
        <el-form-item label="歌手简介">
          <el-input
            v-model="form.description"
            type="textarea"
            rows="4"
            placeholder="请输入歌手简介..."
          />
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
import { ref, reactive, onMounted, onBeforeUnmount } from 'vue'
import { Search, Plus, Close } from '@element-plus/icons-vue'
import { utils, writeFile } from 'xlsx'
import { ElMessage, ElMessageBox, ElLoading } from 'element-plus'
import {
  getArtistList,
  addArtist,
  updateArtist,
  deleteArtist,
  uploadFile,
  importArtists,
  exportArtists,
  getArtistTemplate,
  deleteBatchArtists,
  getTaskProgress,
} from '@/api/modules/admin'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const dialogVisible = ref(false)

// 在 existing variables 附近添加
const avatarFile = ref(null) // 暂存选择的原始文件对象
const previewAvatar = ref('') // 用于本地预览的 Blob URL

// 上传头
const uploadHeaders = {
  Authorization: `Bearer ${localStorage.getItem('admin_token')}`,
}

const query = reactive({
  name: '',
  page: 1,
  region: '',
  size: 10,
})

const form = reactive({
  id: null,
  name: '',
  region: '华语',
  avatar: '',
  description: '',
})

// 获取列表
const fetchData = async () => {
  loading.value = true
  try {
    const res = await getArtistList(query)
    tableData.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

// 弹窗控制
const handleOpenDialog = (row = null) => {
  if (row) {
    Object.assign(form, row)
  } else {
    resetForm()
  }
  dialogVisible.value = true
}

const handleBeforeDialogClose = (done) => {
  resetForm()
  done()
}

const resetForm = () => {
  form.id = null
  form.name = ''
  form.region = '华语'
  form.avatar = ''
  form.description = ''
  avatarFile.value = null
  previewAvatar.value = ''
}

// 进度条状态
const importVisible = ref(false)
const importPercent = ref(0)
const importStatus = ref('')
const importText = ref('')
const fileInput = ref(null)
let timerId = null

// 1. 触发选择
const triggerImport = () => {
  fileInput.value.click()
}

// 2. 轮询逻辑 (复用)
const startPolling = (taskId) => {
  importVisible.value = true
  importStatus.value = ''
  if (importPercent.value === 0) importText.value = '正在处理数据...'

  if (timerId) clearInterval(timerId)

  timerId = setInterval(async () => {
    try {
      const res = await getTaskProgress(taskId)
      const percent = res.data
      importPercent.value = percent

      if (percent < 90) importText.value = `服务器处理中... ${percent}%`
      else importText.value = '即将完成...'

      if (percent >= 100) {
        finishTask('success', '导入完成！')
      }
    } catch (err) {
      finishTask('exception', '导入中断: ' + (err.message || '未知错误'))
    }
  }, 1000)
}

const finishTask = (status, text) => {
  if (timerId) {
    clearInterval(timerId)
    timerId = null
  }
  importStatus.value = status
  importText.value = text
  localStorage.removeItem('import_artist_task_id') // 清理缓存

  if (status === 'success') {
    ElMessage.success('导入成功')
    fetchData()
    setTimeout(() => {
      importVisible.value = false
    }, 2000)
  }
}

// 3. 文件上传处理
const handleFileChange = async (e) => {
  const files = e.target.files
  if (!files || files.length === 0) return

  importVisible.value = true
  importPercent.value = 0
  importStatus.value = ''
  importText.value = '上传 Excel...'

  try {
    // 提交任务
    const res = await importArtists(files[0])
    const taskId = res.data

    // 缓存 ID (防止刷新丢失)
    localStorage.setItem('import_artist_task_id', taskId)

    startPolling(taskId)
  } catch (e) {
    importVisible.value = false
    ElMessage.error('上传失败')
  } finally {
    e.target.value = ''
  }
}

// 4. 挂载时检查未完成任务
onMounted(() => {
  fetchData()
  const savedId = localStorage.getItem('import_artist_task_id')
  if (savedId) {
    startPolling(savedId)
  }
})

// 5. 销毁清理
onBeforeUnmount(() => {
  if (timerId) clearInterval(timerId)
})

const handleExport = async () => {
  const loadingInstance = ElLoading.service({
    text: '正在导出...',
    background: 'rgba(0,0,0,0.7)',
  })
  try {
    const blobData = await exportArtists()
    const url = window.URL.createObjectURL(new Blob([blobData]))
    const link = document.createElement('a')
    link.href = url
    link.setAttribute(
      'download',
      `歌手报表_${new Date().toLocaleDateString()}.xlsx`
    )
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
    ElMessage.success('导出成功')
  } catch (e) {
    ElMessage.error('导出失败')
  } finally {
    loadingInstance.close()
  }
}

// 下载模板
const handleCommand = async (command) => {
  if (command === 'downloadTemplate') {
    try {
      const blob = await getArtistTemplate()
      const url = window.URL.createObjectURL(new Blob([blob]))
      const link = document.createElement('a')
      link.href = url
      link.setAttribute('download', '歌手导入模板.xlsx')
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
      window.URL.revokeObjectURL(url)
    } catch (e) {
      ElMessage.error('模板下载失败')
    }
  }
}
// 提交
const submitForm = async () => {
  if (!form.name) return ElMessage.warning('歌手名称必填')

  // 添加 Loading 遮罩，防止重复点击
  const loadingInstance = ElLoading.service({
    text: '正在处理中...',
    background: 'rgba(0,0,0,0.7)',
  })

  try {
    // 🔥🔥🔥 核心逻辑：如果有新选的头像文件，先执行上传 🔥🔥🔥
    if (avatarFile.value) {
      // 调用通用上传接口
      const res = await uploadFile(
        avatarFile.value, // 文件对象
        'avatar', // 类别
        form.name, // artist参数 (用于生成文件夹: uploads/avatar/周杰伦/)
        null, // album参数 (不适用)
        form.name // name参数 (用于生成文件名: 周杰伦_uuid.jpg)
      )
      // 上传成功后，将返回的网络URL赋值给表单
      form.avatar = res.data.url || res.data
            
    }

    // 之后的逻辑保持不变，提交保存歌手信息
    if (form.id) {
      await updateArtist(form)
      
      ElMessage.success('更新成功')
    } else {
      await addArtist(form)
      ElMessage.success('添加成功')
    }
    dialogVisible.value = false
    fetchData()
  } catch (e) {
    console.error(e)
    // 错误已由拦截器统一处理
  } finally {
    // 关闭 Loading
    loadingInstance.close()
  }
}
// 删除
const handleDelete = (row) => {
  ElMessageBox.confirm('确定删除该歌手吗？', '警告', { type: 'warning' }).then(
    async () => {
      await deleteArtist(row.id)
      ElMessage.success('删除成功')
      fetchData()
    }
  )
}

// ... 变量 ...
const selection = ref([]) // 存储选中的行

// 多选回调
const handleSelectionChange = (val) => {
  selection.value = val
}

// 批量删除逻辑
const handleBatchDelete = () => {
  ElMessageBox.confirm(
    `确定要彻底删除选中的 ${selection.value.length} 位歌手吗？\n注意：如果歌手名下有歌曲，操作将失败。`,
    '严重警告',
    {
      type: 'error',
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
    }
  ).then(async () => {
    const ids = selection.value.map((item) => item.id)
    try {
      const res = await deleteBatchArtists(ids)
      ElMessage.success(res.data)
      fetchData()
    } catch (e) {
      // 如果后端抛出“名下有歌”的异常，request.js 会自动弹出错误提示，这里不用处理
    }
  })
}

// 文件选择回调
const handleAvatarChange = (uploadFile) => {
  const rawFile = uploadFile.raw

  // 1. 校验格式
  const isJPG =
    rawFile.type === 'image/jpeg' ||
    rawFile.type === 'image/png' ||
    rawFile.type === 'image/gif'
  if (!isJPG) {
    ElMessage.error('头像只能是 JPG/PNG/GIF 格式!')
    return
  }

  // 2. 校验大小 (例如限制 2MB)
  const isLt2M = rawFile.size / 1024 / 1024 < 2
  if (!isLt2M) {
    ElMessage.error('头像大小不能超过 2MB!')
    return
  }

  // 3. 暂存文件对象，并在前端生成预览地址
  avatarFile.value = rawFile
  // 注意：需要及时销毁旧的 URL 以释放内存，这里简化处理直接创建新的
  previewAvatar.value = URL.createObjectURL(rawFile)
}

onMounted(() => fetchData())
</script>

<style scoped>
.el-button--danger {
  margin-left: 12px;
}
.admin-page {
  padding: 20px;
  background: #fff;
  min-height: 100%;
}
.toolbar {
  display: flex;
  justify-content: space-between;
  margin-bottom: 20px;
}
.filters {
  display: flex;
  gap: 10px;
}
.search-input {
  width: 220px;
}
.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
.el-button--primary {
  margin-left: 12px;
}

/* 上传样式 */
.avatar-uploader .el-upload {
  border: 1px dashed var(--el-border-color);
  border-radius: 6px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  transition: var(--el-transition-duration-fast);
}
.avatar-uploader .el-upload:hover {
  border-color: var(--el-color-primary);
}
.avatar-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  width: 100px;
  height: 100px;
  text-align: center;
  line-height: 100px;
}
.avatar {
  width: 100px;
  height: 100px;
  display: block;
}

/* ===== 模态框优化样式 ===== */
:deep(.artist-dialog .el-overlay-dialog) {
  display: flex;
  align-items: center;
  justify-content: center;
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  animation: fadeIn 0.28s cubic-bezier(0.23, 1, 0.32, 1);
}

:deep(.artist-dialog .el-dialog) {
  margin: 0 !important;
  position: static !important;
  max-height: 80vh;
  display: flex;
  flex-direction: column;
  animation: slideUp 0.32s cubic-bezier(0.23, 1, 0.32, 1);
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.15);
}

@keyframes fadeIn {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}

@keyframes slideUp {
  from {
    transform: translate3d(0, 40px, 0);
    opacity: 0;
  }
  to {
    transform: translate3d(0, 0, 0);
    opacity: 1;
  }
}

:deep(.artist-dialog .el-dialog__header) {
  border-bottom: 1px solid #ebeef5;
  padding: 16px 24px;
  flex-shrink: 0;
}

:deep(.artist-dialog .el-dialog__body) {
  padding: 16px 24px;
  max-height: calc(80vh - 110px);
  overflow-y: auto;
  flex: 1;
}

:deep(.artist-dialog .el-dialog__footer) {
  border-top: 1px solid #ebeef5;
  padding: 12px 24px;
  background-color: #fafbfc;
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.floating-progress {
  position: fixed;
  bottom: 30px;
  right: 30px;
  width: 320px;
  background: #fff;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.15);
  border-radius: 8px;
  padding: 15px;
  z-index: 9999;
  border: 1px solid #ebeef5;
}
.fp-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 10px;
  font-weight: bold;
  font-size: 14px;
  color: #303133;
}
.fp-text {
  margin-top: 8px;
  font-size: 12px;
  color: #606266;
}
.close-btn {
  cursor: pointer;
}
.close-btn:hover {
  color: #409eff;
}
</style>
