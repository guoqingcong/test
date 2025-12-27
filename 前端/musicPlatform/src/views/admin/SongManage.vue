<template>
  <div class="admin-page">
    <div class="toolbar">
      <div class="filters">
        <el-input
          v-model="query.keyword"
          placeholder="歌名/歌手"
          class="search-input"
          clearable
          @clear="fetchData"
          @keyup.enter="fetchData"
        >
          <template #prefix
            ><el-icon><Search /></el-icon
          ></template>
        </el-input>

        <el-input
          v-model="query.albumName"
          placeholder="搜索专辑"
          class="search-input"
          clearable
          @clear="fetchData"
          @keyup.enter="fetchData"
        >
          <template #prefix
            ><el-icon><Collection /></el-icon
          ></template>
        </el-input>

        <el-select
          v-model="query.status"
          placeholder="状态"
          clearable
          style="width: 120px"
          @change="fetchData"
        >
          <el-option label="待审核" :value="0" />
          <el-option label="已发布" :value="1" />
          <el-option label="已下架" :value="2" />
          <el-option label="已驳回" :value="3" />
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
          type="success"
          :disabled="!selection.length"
          @click="handleBatchAudit(1)"
        >
          <el-icon><Check /></el-icon> 批量通过
        </el-button>
        <el-button
          type="danger"
          :disabled="!selection.length"
          @click="handleBatchAudit(3)"
        >
          <el-icon><Close /></el-icon> 批量驳回
        </el-button>
        <el-button
          type="danger"
          :disabled="!selection.length"
          @click="handleBatchDelete"
        >
          <el-icon><Delete /></el-icon> 批量删除
        </el-button>
        <el-button type="primary" plain @click="handleOpenDialog()">
          <el-icon><Upload /></el-icon> 上传新歌
        </el-button>
        <el-button type="success" plain @click="handleExport">
          <el-icon><Download /></el-icon> 导出报表
        </el-button>
      </div>
      <input
        type="file"
        ref="fileInput"
        style="display: none"
        accept=".xlsx, .xls, .csv"
        @change="handleFileChange"
      />
    </div>

    <el-table
      :data="tableData"
      v-loading="loading"
      border
      stripe
      @selection-change="handleSelectionChange"
    >
      <el-table-column type="selection" width="50" />

      <el-table-column label="封面" width="70">
        <template #default="{ row }">
          <el-image
            :src="row.cover || 'default_cover.png'"
            style="width: 40px; height: 40px; border-radius: 4px"
            fit="cover"
            :preview-src-list="[row.cover]"
            preview-teleported
          />
        </template>
      </el-table-column>

      <el-table-column
        prop="title"
        label="歌名"
        min-width="140"
        show-overflow-tooltip
      />
      <el-table-column label="歌手" min-width="150" show-overflow-tooltip>
        <template #default="{ row }">
          <span>
            {{
              Array.isArray(row.artistName)
                ? row.artistName.join(' / ')
                : (row.artistName || '未知歌手')
            }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="albumName" label="专辑" min-width="120">
  <template #default="{ row }">
    <span>
      {{ Array.isArray(row.albumName) ? row.albumName.join(' / ') : (row.albumName || '单曲') }}
    </span>
  </template>
</el-table-column>

      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="getStatusType(row.status)">{{
            getStatusText(row.status)
          }}</el-tag>
        </template>
      </el-table-column>

      <el-table-column label="操作" min-width="220" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="handlePlay(row)">
            <el-icon><VideoPlay /></el-icon> 试听
          </el-button>
          <el-button link type="primary" @click="handleOpenDialog(row)"
            >编辑</el-button
          >

          <el-button
            v-if="row.status === 1"
            link
            type="warning"
            @click="handleSingleStatus(row, 2)"
            >下架</el-button
          >

          <el-button
            v-if="row.status === 2 || row.status === 3"
            link
            type="success"
            @click="handleSingleStatus(row, 1)"
            >上架</el-button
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

    <div v-if="currentSongUrl" class="player-wrapper">
      <transition name="slide-up">
        <div v-if="showLyricsPanel" class="lyrics-panel">
          <div class="lyrics-header">
            <span>{{ currentSongTitle }} - 歌词预览</span>
            <el-icon class="close-lyrics" @click="showLyricsPanel = false"
              ><Close
            /></el-icon>
          </div>

          <div class="lyrics-content">
            <ul v-if="currentLyrics.length">
              <li
                v-for="(line, index) in currentLyrics"
                :key="index"
                :id="`line-${index}`"
                :class="{ active: index === activeLyricIndex }"
              >
                {{ line.text }}
              </li>
            </ul>
            <div v-else class="no-lyrics">纯音乐 或 暂无歌词</div>
          </div>
        </div>
      </transition>

      <div class="player-bar">
        <div class="song-info">
          <div class="scrolling-text">{{ currentSongTitle }}</div>
        </div>

        <audio
          ref="audioRef"
          :src="currentSongUrl"
          controls
          autoplay
          class="audio-ctrl"
          @timeupdate="handleTimeUpdate"
          @pause="handlePause"
          @loadedmetadata="handleLoadedMetadata"
          @ended="handleEnded"
        ></audio>

        <div class="bar-actions">
          <el-button link @click="showLyricsPanel = !showLyricsPanel">
            <el-icon size="20" :color="showLyricsPanel ? '#409EFF' : '#fff'"
              ><Document
            /></el-icon>
          </el-button>
          <el-icon class="close-player" @click="currentSongUrl = ''"
            ><CloseBold
          /></el-icon>
        </div>
      </div>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑歌曲信息' : '上传新歌曲'"
      width="600px"
      @close="resetForm"
      top="5vh"
    >
      <el-form :model="form" label-width="80px">
        <el-tabs type="border-card">
          <el-tab-pane label="基础信息">
            <el-form-item label="歌曲标题">
              <el-input v-model="form.title" placeholder="请输入歌名" />
            </el-form-item>

            <el-form-item label="歌手名称">
              <el-select
                v-model="form.artistIds"
                multiple
                filterable
                remote
                reserve-keyword
                placeholder="点击选择歌手"
                :remote-method="handleArtistSearch"
                :loading="artistLoading"
                @change="handleArtistSelect"
                @visible-change="handleVisibleChange"
                style="width: 100%"
              >
                <el-option
                  v-for="item in artistOptions"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                >
                  <div class="artist-option-item">
                    <div class="left-info">
                      <el-avatar
                        :size="24"
                        :src="
                          item.avatar ||
                          'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'
                        "
                        style="margin-right: 8px; vertical-align: middle"
                      />
                      <span class="artist-name">{{ item.name }}</span>
                      <span class="artist-id">(ID: {{ item.id }})</span>
                    </div>
                  </div>
                </el-option>
              </el-select>
            </el-form-item>

           <el-form-item label="所属专辑">
  <el-select
    v-model="form.albumId" 
    multiple
    filterable
    remote
    reserve-keyword
    placeholder="点击选择专辑"
    :remote-method="handleAlbumSearch"
    :loading="albumLoading"
    @visible-change="handleAlbumVisibleChange"
  >
    <el-option
      v-for="item in albumOptions"
      :key="item.id"
      :label="item.name"
      :value="item.id"
    >
      <div class="rich-option-item">
        <el-avatar shape="square" :size="24" :src="item.cover || defaultAlbumCover" />
        <div class="info">
          <span class="name">{{ item.name }}</span>
          <span class="id">ID: {{ item.id }}</span>
        </div>
      </div>
    </el-option>
  </el-select>
</el-form-item>
            <el-form-item label="歌曲封面">
              <el-upload
                class="avatar-uploader"
                action="#"
                :auto-upload="false"
                :show-file-list="false"
                :on-change="handleCoverChange"
              >
                <img
                  v-if="previewCover || form.cover"
                  :src="previewCover || form.cover"
                  class="avatar"
                />
                <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
                <p class="upload-limit-text">JPG/PNG 格式，不超过 5MB</p>
              </el-upload>
            </el-form-item>

            <el-form-item label="音乐文件">
              <el-upload
                class="music-uploader"
                drag
                action="#"
                :auto-upload="false"
                :limit="1"
                :on-change="handleMusicChange"
                :on-exceed="handleExceed"
                ref="musicUploadRef"
              >
                <div v-if="musicFile || form.url" class="file-success">
                  <el-icon color="#67C23A" size="40"><Headset /></el-icon>
                  <p>
                    {{
                      musicFile
                        ? musicFile.name
                        : '当前已有文件，点击或拖拽可替换'
                    }}
                  </p>
                  <p v-if="!musicFile" class="file-url">{{ form.url }}</p>
                </div>
                <div v-else>
                  <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
                  <div class="el-upload__text">
                    拖拽音频(MP3/WAV/FLAC) 到此处或 <em>点击选择</em>
                  </div>
                  <p class="upload-limit-text">
                    支持格式：MP3、WAV、FLAC、OGG、AAC | 最大 100MB
                  </p>
                </div>
              </el-upload>
            </el-form-item>

            <el-form-item label="状态">
              <el-radio-group v-model="form.status">
                <el-radio :label="1">直接发布</el-radio>
                <el-radio :label="0">待审核</el-radio>
                <el-radio :label="2">下架</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-tab-pane>

          <el-tab-pane label="歌词设置">
            <el-upload
              class="lyrics-uploader"
              action="#"
              :auto-upload="false"
              :show-file-list="false"
              accept=".lrc,.txt"
              :on-change="handleLyricsImport"
            >
              <el-button type="primary" plain size="small">
                <el-icon><Document /></el-icon> 导入 .lrc 文件
              </el-button>
              <span class="upload-tip"> (自动读取文件内容到下方文本框)</span>
            </el-upload>

            <el-input
              v-model="form.lyrics"
              type="textarea"
              :rows="15"
              placeholder="[00:00.00] 作词 : 方文山&#10;[00:01.00] 作曲 : 周杰伦&#10;[00:10.00] 歌词内容..."
              style="margin-top: 10px; font-family: monospace"
            />
          </el-tab-pane>
        </el-tabs>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm">确定保存</el-button>
      </template>
    </el-dialog>
  </div>

  <transition name="el-fade-in-linear">
      <div v-if="importVisible" class="floating-progress">
        <div class="fp-header">
          <span>批量导入中...</span>
          <el-icon v-if="importStatus !== ''" class="close-btn" @click="importVisible = false"><Close /></el-icon>
        </div>
        
        <el-progress 
          :percentage="importPercent" 
          :status="importStatus" 
          :stroke-width="10"
        />
        
        <div class="fp-text">{{ importText }}</div>
      </div>
    </transition>
</template>

<script setup>
import {
  Search,
  Check,
  Close,
  Upload,
  VideoPlay,
  Delete,
  Document,
  DocumentAdd,
  UploadFilled,
  Headset,
  CloseBold,
} from '@element-plus/icons-vue' // 引入新图标
import * as XLSX from 'xlsx' // 可选：如果你想在前端生成模板，或者直接让后端提供下载链接
import { utils, writeFile } from 'xlsx'

import { ref, reactive, onMounted, computed,onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox, ElLoading } from 'element-plus'
import {
  getSongList,
  auditSongs,
  addSong,
  updateSong,
  deleteSong,
  searchArtists,
  importSongs,
  uploadFile,
  deleteBatchSongs,
  EXPORT_SONG_URL,
  exportSongs,
  getSongTemplate,
  importSongsTask, getTaskProgress,searchAlbums
} from '@/api/modules/admin'


// 状态变量
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const selection = ref([])
const dialogVisible = ref(false)

// 批量导入
const fileInput = ref(null)

// 播放器状态
const currentSongUrl = ref('')
const currentSongTitle = ref('')

// 歌手搜索相关的状态
const artistLoading = ref(false)
const artistOptions = ref([])

// 暂存待上传的原始文件
const musicFile = ref(null) // 音乐文件对象
const coverFile = ref(null) // 封面文件对象
const previewCover = ref('') // 封面本地预览图(Base64)
const musicUploadRef = ref(null) // 音乐上传组件引用

const albumLoading = ref(false)
const albumOptions = ref([]) // 存储查询到的专辑列表

// 专辑远程搜索逻辑
// const handleAlbumSearch = async (query) => {
//   if (!query) return
//   albumLoading.value = true
//   try {
//     // 假设你有一个 searchAlbums 的 API
//     const res = await searchAlbums(query) 
//     albumOptions.value = res.data
//   } finally {
//     albumLoading.value = false
//   }
// }

// 查询参数
const query = reactive({
  keyword: '',
  status: null,
  albumName: '',
  page: 1,
  size: 10,
})

// 表单数据
const form = reactive({
  id: null,
  title: '',
  artistId: [],   // 对应后端 List<Long> artistId
  albumId: [],    // 对应后端 List<Long> albumId
  cover: '',
  url: '',
  status: 1,
  lyrics: '',
  // 移除冗余的 artistIds, albumIds
})


const handleAlbumVisibleChange = (visible) => {
  if (visible && albumOptions.value.length === 0) {
    handleAlbumSearch(''); // 加载默认专辑列表
  }
}

const handleAlbumSearch = async (query) => {
  albumLoading.value = true;
  try {
    const res = await searchAlbums(query); // 对应 AdminContentController 路由
    albumOptions.value = res.data;
  } finally {
    albumLoading.value = false;
  }
}

// 🔥 新增：下拉框显示时触发 (解决“不输入不显示”的问题)
const handleVisibleChange = (visible) => {
  if (visible && artistOptions.value.length === 0) {
    // 传入空字符串，后端不查条件，直接返回前10个热门歌手
    handleArtistSearch('')
  }
}

// const handleExport = () => {
//   // 拼接 Token，因为直接访问 URL 不会走 axios 拦截器
//   const token = localStorage.getItem('admin_token')
//   const url = `http://localhost:8080${EXPORT_SONG_URL}?token=${token}` // 后端拦截器需要支持 query param token 验证，或者简单点直接放行 export 接口

//   // 简单粗暴的方式：
//   window.location.href = url
// }

// 导出按钮逻辑
const handleExport = async () => {
  const loadingInstance = ElLoading.service({
    text: '正在生成报表...',
    background: 'rgba(0,0,0,0.7)',
  })

  try {
    // 1. 请求后端 (返回的是 Blob 数据)
    const blobData = await exportSongs()

    // 2. 创建下载链接
    const url = window.URL.createObjectURL(new Blob([blobData]))
    const link = document.createElement('a')
    link.href = url

    // 3. 设置文件名 (可以自定义，也可以加上时间戳)
    const fileName = `歌曲库报表_${new Date().toLocaleDateString()}.xlsx`
    link.setAttribute('download', fileName)

    // 4. 触发点击并清理
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url) // 释放内存

    ElMessage.success('导出成功')
  } catch (e) {
    console.error(e)
    ElMessage.error('导出失败')
  } finally {
    loadingInstance.close()
  }
}

// 上传时的额外参数
const uploadData = computed(() => ({
  category: 'song', // 告诉后端这是歌曲
  // 尝试从表单获取歌手名和专辑名，如果没有则为空
  // 注意：如果是先选文件再填表单，这里可能为空，就会存入 unknown 文件夹，这是正常的
  artist: form.artistName || 'unknown',
  album: form.albumName || 'single',
}))

// 封面上传参数
const coverUploadData = computed(() => ({
  category: 'cover',
  artist: form.artistName || 'unknown',
  album: form.albumName || 'single',
}))

// 1. 触发文件选择
const triggerImport = () => {
  fileInput.value.click()
}

// 2. 处理文件上传
// const handleFileChange = async (e) => {
//   const files = e.target.files
//   if (!files || files.length === 0) return

//   const loadingInstance = ElLoading.service({
//     text: '正在导入中...',
//     background: 'rgba(0,0,0,0.7)',
//   })

//   try {
//     await importSongs(files[0])
//     ElMessage.success('批量导入成功！')
//     fetchData() // 刷新列表
//   } catch (error) {
//     console.error(error)
//     // 错误提示已由拦截器处理
//   } finally {
//     loadingInstance.close()
//     // 清空 input，否则同名文件无法再次触发 change
//     e.target.value = ''
//   }
// }


// ... 变量定义 ...
const importVisible = ref(false)
const importPercent = ref(0)
const importStatus = ref('')
const importText = ref('')
let timerId = null

// 🔥 1. 提取轮询逻辑 (独立函数)
const startPolling = (taskId) => {
  // 恢复 UI 状态
  importVisible.value = true
  importStatus.value = ''
  
  // 如果是恢复的任务，显示这个提示
  if (importPercent.value === 0) {
    importText.value = '正在恢复任务进度...' 
  }

  // 清除可能存在的旧定时器
  if (timerId) clearInterval(timerId)

  // 开始轮询
  timerId = setInterval(async () => {
    try {
      const progressRes = await getTaskProgress(taskId)
      const percent = progressRes.data
      importPercent.value = percent
      
      // 更新文字提示
      if (percent < 90) {
        importText.value = `服务器处理中... ${percent}%`
      } else {
        importText.value = '文件处理即将完成，请稍候...'
      }

      if (percent >= 100) {
        finishTask('success', '导入全部完成！')
      }
      
    } catch (err) {
      // 这里的 err.message 可能是 "未知任务" (后端重启了) 或其他错误
      finishTask('exception', '导入中断: ' + (err.message || '未知错误'))
    }
  }, 1000)
}

// 🔥 2. 结束任务处理 (清理工作)
const finishTask = (status, text) => {
  if (timerId) {
    clearInterval(timerId)
    timerId = null
  }
  
  importStatus.value = status
  importText.value = text
  
  // 🔥🔥🔥 关键：任务结束，清理 LocalStorage 🔥🔥🔥
  localStorage.removeItem('import_task_id')

  if (status === 'success') {
    ElMessage.success('批量导入成功')
    fetchData() // 刷新列表
    setTimeout(() => { importVisible.value = false }, 2000)
  } else {
    // 失败时不自动关闭，让用户看到错误，但允许手动关闭
  }
}

// 🔥 3. 修改文件选择处理 (开始任务)
const handleFileChange = async (e) => {
  const files = e.target.files
  if (!files || files.length === 0) return
  
  importVisible.value = true
  importPercent.value = 0
  importStatus.value = ''
  importText.value = '正在上传 Excel...'

  try {
    const res = await importSongsTask(files[0])
    const taskId = res.data
    
    // 🔥🔥🔥 关键：保存 TaskID 到 LocalStorage 🔥🔥🔥
    localStorage.setItem('import_task_id', taskId)
    
    // 开始轮询
    startPolling(taskId)
    
  } catch (error) {
    importVisible.value = false
    ElMessage.error('上传失败')
  } finally {
    e.target.value = ''
  }
}

// 🔥 4. 页面加载时检查是否有未完成的任务
onMounted(() => {
  fetchData() // 原有的逻辑
  
  // 检查是否有中断的任务
  const savedTaskId = localStorage.getItem('import_task_id')
  if (savedTaskId) {
    console.log('检测到后台有未完成的导入任务，正在恢复进度...')
    startPolling(savedTaskId)
  }
})

// 组件销毁时清理定时器 (防止内存泄漏，但保留 LocalStorage 以便下次回来继续)
onBeforeUnmount(() => {
  if (timerId) clearInterval(timerId)
})

// 3. 处理下拉菜单（下载模板）
const handleCommand = async (command) => {
  if (command === 'downloadTemplate') {
    try {
      const blob = await getSongTemplate()
      const url = window.URL.createObjectURL(new Blob([blob]))
      const link = document.createElement('a')
      link.href = url
      link.setAttribute('download', '歌曲导入模板.xlsx') // 文件名
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
      window.URL.revokeObjectURL(url)
    } catch (e) {
      ElMessage.error('模板下载失败')
    }
  }
}

// 🔥 修改：搜索逻辑 (兼容空字符串)
const handleArtistSearch = async (query) => {
  artistLoading.value = true
  try {
    // 如果 query 为空，后端 searchArtists 接口需要支持返回默认列表
    // 建议修改后端 searchArtists 接口：如果 keyword 为空，去掉 like 条件，直接 limit 10
    const res = await searchArtists(query)
    artistOptions.value = res.data
  } finally {
    artistLoading.value = false
  }
}

// 🔥 修改：多选后自动拼接名字
const handleArtistSelect = (val) => {
  // val 是 ID 数组 [1, 2]
  const names = []
  val.forEach((id) => {
    const target = artistOptions.value.find((item) => item.id === id)
    // 如果当前options里找不到(可能是回显的旧数据)，则不处理
    if (target) names.push(target.name)
  })

  // 只有在用户手动选择时才更新名字，避免覆盖回显逻辑
  if (names.length > 0) {
    form.artistName = names.join(' / ')
  }
}
// 1. 获取数据
const fetchData = async () => {
  loading.value = true
  try {
    const res = await getSongList(query)
    tableData.value = res.data.records
    total.value = res.data.total
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

// 2. 批量审核
const handleSelectionChange = (val) => (selection.value = val)

const handleBatchAudit = (status) => {
  const actionText = status === 1 ? '通过' : '驳回'
  ElMessageBox.confirm(
    `确定要批量${actionText}选中的 ${selection.value.length} 首歌曲吗？`,
    '提示',
    { type: 'warning' }
  ).then(async () => {
    const ids = selection.value.map((item) => item.id)
    await auditSongs({ ids, status, remark: `管理员批量${actionText}` })
    ElMessage.success('操作成功')
    fetchData()
  })
}

// 批量删除逻辑
const handleBatchDelete = () => {
  ElMessageBox.confirm(
    `确定要彻底删除选中的 ${selection.value.length} 首歌曲吗？此操作不可恢复！`,
    '严重警告',
    { type: 'error', confirmButtonText: '确认删除', cancelButtonText: '取消' }
  ).then(async () => {
    const ids = selection.value.map((item) => item.id)
    await deleteBatchSongs(ids)
    ElMessage.success('删除成功')
    fetchData() // 刷新
  })
}

// 新增状态
const currentLyrics = ref([]) // 存储解析后的歌词数组 [{time: 12.5, text: '歌词'}]
const showLyricsPanel = ref(false) // 是否展开歌词面板
const audioRef = ref(null) // 绑定 audio 元素
const activeLyricIndex = ref(0) // 当前高亮的歌词行
const currentSongId = ref(null) // 当前播放歌曲 id（用于恢复位置）

// 🔥 核心工具：LRC 解析器
const parseLyrics = (lrcString) => {
  if (!lrcString) return []
  const lines = lrcString.split('\n')
  const result = []
  const timeReg = /\[(\d{2}):(\d{2})\.(\d{2,3})\]/

  lines.forEach((line) => {
    const match = timeReg.exec(line)
    if (match && line.replace(timeReg, '').trim()) {
      // 计算秒数
      const minutes = parseInt(match[1])
      const seconds = parseInt(match[2])
      const milliseconds = parseInt(match[3])
      const time = minutes * 60 + seconds + milliseconds / 1000
      const text = line.replace(timeReg, '').trim()
      result.push({ time, text })
    }
  })
  return result
}

// 🔥 修改播放逻辑：加载歌词
const computeLyricIndexFromTime = (time) => {
  if (!currentLyrics.value || currentLyrics.value.length === 0) return 0
  // 如果当前时间在第一句之前，返回第一句（0）而不是最后一行
  if (time < currentLyrics.value[0].time) return 0

  for (let i = 0; i < currentLyrics.value.length; i++) {
    const next = currentLyrics.value[i + 1]
    if (time >= currentLyrics.value[i].time && (!next || time < next.time))
      return i
  }
  return currentLyrics.value.length - 1
}

const savePlaybackState = (id, time) => {
  try {
    const data = { id, time, url: currentSongUrl.value }
    localStorage.setItem('lastPlayback', JSON.stringify(data))
  } catch (e) {
    // ignore
  }
}

const clearPlaybackState = (id) => {
  try {
    const saved = JSON.parse(localStorage.getItem('lastPlayback') || 'null')
    if (saved && saved.id === id) localStorage.removeItem('lastPlayback')
  } catch (e) {}
}

const handlePlay = (row) => {
  if (!row.url) return ElMessage.warning('无播放链接')

  currentSongId.value = row.id || null
  currentSongUrl.value = row.url
  currentSongTitle.value = row.title

  // 解析歌词
  if (row.lyrics) {
    currentLyrics.value = parseLyrics(row.lyrics)
    showLyricsPanel.value = true // 自动展开面板
  } else {
    currentLyrics.value = [{ time: 0, text: '暂无歌词' }]
  }

  // 恢复播放位置（如果存在）
  try {
    const saved = JSON.parse(localStorage.getItem('lastPlayback') || 'null')
    if (saved && saved.id === currentSongId.value && saved.time) {
      // 等待 audio 元素加载元数据后设置 currentTime
      const applySavedTime = () => {
        try {
          if (audioRef.value && !isNaN(saved.time)) {
            audioRef.value.currentTime = saved.time
            // 根据时间设置高亮行
            activeLyricIndex.value = computeLyricIndexFromTime(saved.time)
            // 滚动歌词到高亮行
            const el = document.getElementById(`line-${activeLyricIndex.value}`)
            if (el) el.scrollIntoView({ behavior: 'auto', block: 'center' })
          }
        } catch (e) {}
      }

      if (audioRef.value) {
        if (audioRef.value.readyState >= 1) {
          applySavedTime()
        } else {
          audioRef.value.addEventListener('loadedmetadata', applySavedTime, {
            once: true,
          })
        }
      }
    } else {
      // 新歌播放时重置高亮到第一行并滚动到顶部
      activeLyricIndex.value = 0
      setTimeout(() => {
        const el = document.getElementById(`line-0`)
        if (el) el.scrollIntoView({ behavior: 'auto', block: 'start' })
      }, 120)
    }
  } catch (e) {
    activeLyricIndex.value = 0
  }
}

// 🔥 监听播放进度，高亮歌词 (可选优化)
const handleTimeUpdate = (e) => {
  const currentTime = e.target.currentTime
  // 找到当前时间对应的歌词索引并更新高亮
  const index = computeLyricIndexFromTime(currentTime)
  if (index !== -1 && index !== activeLyricIndex.value) {
    activeLyricIndex.value = index
    const el = document.getElementById(`line-${index}`)
    if (el) el.scrollIntoView({ behavior: 'smooth', block: 'center' })
  }

  // 保存播放进度以便下次恢复（频繁更新是可以的，localStorage 写入开销很小）
  if (currentSongId.value) savePlaybackState(currentSongId.value, currentTime)
}

const handlePause = () => {
  if (currentSongId.value && audioRef.value) {
    try {
      savePlaybackState(currentSongId.value, audioRef.value.currentTime)
    } catch (e) {}
  }
}

const handleLoadedMetadata = () => {
  // 在 loadedmetadata 时也尝试恢复（兼容部分浏览器加载顺序）
  try {
    const saved = JSON.parse(localStorage.getItem('lastPlayback') || 'null')
    if (
      saved &&
      saved.id === currentSongId.value &&
      !isNaN(saved.time) &&
      audioRef.value
    ) {
      audioRef.value.currentTime = saved.time
      activeLyricIndex.value = computeLyricIndexFromTime(saved.time)
      const el = document.getElementById(`line-${activeLyricIndex.value}`)
      if (el) el.scrollIntoView({ behavior: 'auto', block: 'center' })
    }
  } catch (e) {}
}

const handleEnded = () => {
  // 到达结尾时清除记录（或可保留为 0），这里选择清除
  if (currentSongId.value) clearPlaybackState(currentSongId.value)
}

// 关闭弹窗时的处理
const handleBeforeDialogClose = (done) => {
  resetForm()
  artistOptions.value = []
  done()
}

// --- 1. 封面选择回调 ---
const handleCoverChange = (uploadFile) => {
  const rawFile = uploadFile.raw

  // 校验图片
  if (rawFile.type !== 'image/jpeg' && rawFile.type !== 'image/png') {
    ElMessage.error('封面必须是 JPG/PNG 格式!')
    return
  } else if (rawFile.size / 1024 / 1024 > 5) {
    ElMessage.error('封面大小不能超过 5MB!')
    return
  }

  // 保存文件对象，用于稍后上传
  coverFile.value = rawFile
  // 生成本地预览图
  previewCover.value = URL.createObjectURL(rawFile)
}

// --- 2. 音乐选择回调 ---
const handleMusicChange = (uploadFile) => {
  const rawFile = uploadFile.raw

  // 校验格式
  const allowedTypes = [
    'audio/mpeg', // .mp3
    'audio/wav', // .wav (标准)
    'audio/x-wav', // .wav (部分浏览器/系统)
    'audio/flac', // .flac
    'audio/x-flac', // .flac
    'audio/ogg', // .ogg
    'audio/mp4', // .m4a
    'audio/aac', // .aac
  ]

  const isValidType =
    allowedTypes.includes(rawFile.type) ||
    rawFile.name.toLowerCase().endsWith('.flac') ||
    rawFile.name.toLowerCase().endsWith('.wav')

  if (!isValidType) {
    ElMessage.error('仅支持 MP3, WAV, FLAC, OGG, AAC 格式!')
    musicUploadRef.value?.clearFiles()
    return
  }

  // 校验文件大小 (最大 100MB)
  if (rawFile.size / 1024 / 1024 > 100) {
    ElMessage.error('文件大小不能超过 100MB!')
    musicUploadRef.value?.clearFiles()
    return
  }

  // 校验通过 - 保存文件对象
  musicFile.value = rawFile

  // 智能回填歌名 (如果没填)
  if (!form.title) {
    const name = rawFile.name.substring(0, rawFile.name.lastIndexOf('.'))
    form.title = name
  }
}

// 处理文件超出限制 (覆盖旧文件)
const handleExceed = (files) => {
  musicUploadRef.value.clearFiles()
  const file = files[0]
  musicUploadRef.value.handleStart(file)
}

// --- 3. 重置表单逻辑更新 ---
const resetForm = () => {
  form.id = null
  form.title = ''
  form.artistName = ''
  form.albumName = ''
  form.cover = ''
  form.url = ''
  form.status = 1
  form.artistIds = []
  form.lyrics = ''
  // 清空暂存文件
  musicFile.value = null
  coverFile.value = null
  previewCover.value = ''
  if (musicUploadRef.value) musicUploadRef.value.clearFiles()
}

// 打开弹窗时的回显逻辑
const handleOpenDialog = (row = null) => {
  resetForm() 
  if (row) {
    // 使用深拷贝或选择性赋值，避免引用污染
    Object.assign(form, row)

    // 重点：处理歌手回显
    if (row.artists) {
      artistOptions.value = row.artists.map(a => ({ id: a.id, name: a.name, avatar: a.avatar }))
    }
    
    // 重点：修正 albumId 的赋值逻辑
    // 如果后端传回的是数组，直接赋值，不要套在 [] 里
    if (Array.isArray(row.albumId)) {
        form.albumId = row.albumId; 
    } else if (row.albumId) {
        form.albumId = [row.albumId]; // 兼容旧的长整型数据
    }
    
    // 同样处理歌手 ID
    if (Array.isArray(row.artistId)) {
        form.artistId = row.artistId;
    }
  }
  dialogVisible.value = true
}

// 🔥🔥🔥 新增：解析 LRC 文件逻辑 🔥🔥🔥
const handleLyricsImport = (uploadFile) => {
  const rawFile = uploadFile.raw

  // 1. 校验格式
  const suffix = rawFile.name
    .substring(rawFile.name.lastIndexOf('.') + 1)
    .toLowerCase()
  if (suffix !== 'lrc' && suffix !== 'txt') {
    ElMessage.error('请选择 .lrc 或 .txt 格式的歌词文件')
    return
  }

  // 2. 使用 FileReader 读取文本内容
  const reader = new FileReader()

  // 处理编码：LRC 通常是 UTF-8 或 GBK，这里默认 UTF-8
  reader.readAsText(rawFile, 'UTF-8')

  reader.onload = (e) => {
    // 读取成功，将内容赋值给表单
    const content = e.target.result
    form.lyrics = content
    ElMessage.success('歌词导入成功')
  }

  reader.onerror = () => {
    ElMessage.error('文件读取失败')
  }
}
// 5. 提交表单
const submitForm = async () => {
  if (!form.title) return ElMessage.warning('歌名必填')

  const loadingInstance = ElLoading.service({
    text: '正在处理...',
    background: 'rgba(0,0,0,0.7)',
  })

  try {
    // A. 上传封面
    if (coverFile.value) {
      // 🔥 计算封面名：有专辑名用专辑名，没有用歌名
      const coverName = form.albumName ? form.albumName : form.title
      const res = await uploadFile(
        coverFile.value, 
        'cover', 
        Array.isArray(form.artistName) ? form.artistName.join('_') : form.artistName, 
        form.albumName,
        coverName // 🔥 传入计算好的名字
      )
      form.cover = res.data.url || res.data
    }

    // B. 上传音乐
    if (musicFile.value) {
      
      const res = await uploadFile(
        musicFile.value,
        'song',
        Array.isArray(form.artistName)
          ? form.artistName.join('/')
          : form.artistName,
        form.albumName,
        form.title // 🔥 传入歌名作为文件名 (如 "七里香_uuid.mp3")
      )
      form.url = res.data.url || res.data
      console.log('音乐文件上传结果：', form.url)
      
    }

    
    // 构造提交参数
    // 只发送后端实体类需要的持久化字段，删除前端用的临时展示字段
    const { artists, artistIds, albumIds, ...submitData } = form;

    // 确保发送前 artistName 是符合后端定义的（如果是更新，最好设为 null 让后端重算）
    submitData.artistName = null;
    submitData.albumName = null;

    
    // C. 保存歌曲信息 (发送 payload 而不是 form)
    if (form.id) {
      await updateSong(submitData) // 使用 submitData
      ElMessage.success('更新成功')
    } else {
      await addSong(submitData) // 使用 submitData
      ElMessage.success('发布成功')
    }
    // 🔥🔥🔥 核心修复结束 🔥🔥🔥

    dialogVisible.value = false
    fetchData()
  } catch (e) {
    console.error(e)
  } finally {
    loadingInstance.close()
  }
}

// 6. 单个下架/上架
const handleSingleStatus = async (row, status) => {
  try {
    await updateSong({ id: row.id, status })
    ElMessage.success('状态已更新')
    fetchData()
  } catch (e) {}
}

// 7. 删除
const handleDelete = (row) => {
  ElMessageBox.confirm('确定删除该歌曲吗？此操作不可恢复。', '警告', {
    type: 'warning',
  }).then(async () => {
    await deleteSong(row.id)
    ElMessage.success('删除成功')
    fetchData()
  })
}

// 辅助显示
const getStatusType = (s) =>
  ({ 0: 'warning', 1: 'success', 2: 'info', 3: 'danger' }[s] || 'info')
const getStatusText = (s) =>
  ({ 0: '待审核', 1: '已发布', 2: '已下架', 3: '已驳回' }[s] || '未知')

onMounted(() => fetchData())
</script>

<style scoped>
.admin-page {
  padding: 20px;
  background: #fff;
  min-height: 100%;
  position: relative;
  padding-bottom: 60px;
}
.toolbar {
  display: flex;
  justify-content: space-between;
  margin-bottom: 20px;
  flex-wrap: wrap;
  gap: 10px;
}
.filters {
  display: flex;
  gap: 10px;
}
.actions {
  display: flex;
  gap: 10px;
}

.el-button--success {
  margin-left: 12px;
}
.search-input {
  width: 200px;
}
.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

/* 播放器容器 */
.player-wrapper {
  position: fixed;
  bottom: 0;
  left: 0;
  width: 100%;
  z-index: 2000;
  display: flex;
  flex-direction: column;
  align-items: center;
  pointer-events: none; /* 除播放器区域外阻止交互 */
}

/* 底部控制条：限制最大宽度并居中 */
.player-bar {
  max-width: 980px;
  width: calc(100% - 40px);
  background: rgba(33, 33, 33, 0.95);
  backdrop-filter: blur(6px);
  padding: 10px 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 -6px 18px rgba(0, 0, 0, 0.18);
  border-radius: 8px 8px 0 0;
  margin: 0 auto 10px auto;
  pointer-events: auto; /* 允许与播放器交互 */
}

.song-info {
  width: 200px;
  color: #fff;
  font-weight: bold;
  overflow: hidden;
}
.audio-ctrl {
  flex: 1;
  margin: 0 20px;
  height: 32px;
}
.bar-actions {
  display: flex;
  gap: 15px;
  align-items: center;
}
.close-player {
  cursor: pointer;
  color: #fff;
  font-size: 20px;
}

/* 歌词面板 */
.lyrics-panel {
  width: 360px; /* 适中宽度，避免过宽 */
  height: 360px;
  background: rgba(40, 44, 52, 0.98);
  border-radius: 8px 8px 0 0;
  margin-right: 28px; /* 靠右一点 */
  align-self: flex-end; /* 放在右下角 */
  display: flex;
  flex-direction: column;
  box-shadow: 0 -6px 26px rgba(0, 0, 0, 0.35);
  margin-bottom: 0px; /* 紧贴控制条 */
  pointer-events: auto;
}

.lyrics-header {
  padding: 10px 15px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
  color: #fff;
  display: flex;
  justify-content: space-between;
  font-size: 14px;
}
.close-lyrics {
  cursor: pointer;
}

.lyrics-content {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  text-align: center;
  color: #aaa;
}

.lyrics-content ul {
  padding: 0;
  margin: 0;
  list-style: none;
}
.lyrics-content li {
  margin-bottom: 12px;
  transition: all 0.3s;
  font-size: 14px;
}
.lyrics-content li.active {
  color: #409eff;
  font-size: 16px;
  font-weight: bold;
  transform: scale(1.05);
}


/* 动画 */
.slide-up-enter-active,
.slide-up-leave-active {
  transition: transform 0.3s ease, opacity 0.3s ease;
}
.slide-up-enter-from,
.slide-up-leave-to {
  transform: translateY(20px);
  opacity: 0;
}

/* 封面上传器样式 (模仿 Element Plus 官网示例) */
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
  border-radius: 6px;
}

/* 上传限制文本 - 浅色提示 */
.upload-limit-text {
  font-size: 11px;
  color: #a8abb2;
  margin-top: 8px;
  line-height: 1.4;
}

.upload-tip {
  font-size: 12px;
  color: #999;
  margin-top: 5px;
  line-height: 1.2;
}

/* 音乐上传样式 */
.music-uploader {
  width: 100%;
}

.music-uploader :deep(.el-upload-dragger) {
  border: 2px dashed #dcdfe6;
  background-color: #fafbfc;
  border-radius: 8px;
  transition: all 0.3s ease;
  padding: 24px 20px;
}

.music-uploader :deep(.el-upload-dragger:hover) {
  border-color: #409eff;
  background-color: #f5f7fa;
}

.music-uploader :deep(.el-upload-dragger.is-dragover) {
  border-color: #409eff;
  background-color: #ecf5ff;
}

.file-success {
  padding: 20px 0;
  text-align: center;
}

.file-url {
  font-size: 12px;
  color: #999;
  margin-top: 5px;
  word-break: break-all;
}

/* ===== 模态框优化样式 ===== */
:deep(.song-dialog .el-overlay-dialog) {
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

:deep(.song-dialog .el-dialog) {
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

:deep(.song-dialog .el-dialog__header) {
  border-bottom: 1px solid #ebeef5;
  padding: 16px 24px;
  flex-shrink: 0;
}

:deep(.song-dialog .el-dialog__body) {
  padding: 14px 24px;
  max-height: calc(80vh - 110px);
  overflow-y: auto;
  flex: 1;
}

:deep(.song-dialog .el-dialog__footer) {
  border-top: 1px solid #ebeef5;
  padding: 12px 24px;
  background-color: #fafbfc;
}

.song-form :deep(.el-form-item) {
  margin-bottom: 10px;
}

.song-form :deep(.el-form-item:last-of-type) {
  margin-bottom: 0;
}

.song-form :deep(.el-form-item__label) {
  font-weight: 500;
  color: #303133;
}

/* 区块分割线 */
.form-section-divider {
  height: 1px;
  background: linear-gradient(
    90deg,
    transparent,
    #ebeef5 10%,
    #ebeef5 90%,
    transparent
  );
  margin: 10px 0 8px 0;
}

/* ===== 上传区域优化 ===== */
.music-uploader :deep(.el-upload-dragger) {
  border: 2px dashed #dcdfe6;
  background-color: #fafbfc;
  border-radius: 8px;
  transition: all 0.3s ease;
  padding: 24px 20px;
}

.music-uploader :deep(.el-upload-dragger:hover) {
  border-color: #409eff;
  background-color: #f5f7fa;
}

.music-uploader :deep(.el-upload-dragger.is-dragover) {
  border-color: #409eff;
  background-color: #ecf5ff;
}

/* 空状态 UI */
.empty-state {
  text-align: center;
  padding: 6px 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.upload-icon {
  font-size: 42px;
  color: #b3bcc5;
  margin-bottom: 6px;
}

.upload-title {
  font-size: 13px;
  font-weight: 500;
  color: #303133;
  margin: 4px 0 2px 0;
}

.upload-hint {
  font-size: 12px;
  color: #909399;
  margin: 2px 0;
}

.upload-size {
  font-size: 11px;
  color: #c0c4cc;
  margin: 2px 0 0 0;
}

/* 文件已上传状态 */
.file-success {
  padding: 16px 20px;
  text-align: center;
}

.success-badge {
  width: 70px;
  height: 70px;
  background: #f0f9ff;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 8px;
  border: 2px solid #b3e5fc;
}

.success-text {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
  margin: 4px 0 6px 0;
}

.file-url-text {
  font-size: 12px;
  color: #606266;
  word-break: break-all;
  margin: 6px 0 8px 0;
  max-height: 45px;
  overflow: hidden;
  text-overflow: ellipsis;
  line-height: 1.5;
  background: #f5f7fa;
  padding: 6px 8px;
  border-radius: 4px;
}

.replace-tip {
  font-size: 12px;
  color: #67c23a;
  margin: 0;
}

/* ===== 对话框底部 ===== */
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.submit-btn {
  min-width: 100px;
}

/* 下拉框选项样式 */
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

.floating-progress {
  position: fixed;
  bottom: 30px;
  right: 30px;
  width: 320px;
  background: #fff;
  box-shadow: 0 4px 16px rgba(0,0,0,0.15);
  border-radius: 8px;
  padding: 15px;
  z-index: 9999; /* 保证最上层 */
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
.close-btn:hover { color: #409EFF; }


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
