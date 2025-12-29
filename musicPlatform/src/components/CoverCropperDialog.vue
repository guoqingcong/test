<template>
  <el-dialog 
    v-model="visible" 
    title="编辑封面" 
    width="600px" 
    :close-on-click-modal="false"
    append-to-body
    class="cover-cropper-dialog"
    @closed="handleClosed"
  >
    <div class="cropper-layout">
      <!-- 左侧主区域：裁剪或上传 -->
      <div class="cropper-main">
        <!-- 情况A：已有图片（文件或初始网络图），显示裁剪器/预览器 -->
        <div class="cropper-stage" v-if="imgSrc" ref="stageRef" @mousedown.self="preventDrag">
          <img :src="imgSrc" class="source-img" :style="sourceImgStyle" draggable="false" @load="onImgLoad" />
          <div class="cropper-mask" :style="sourceImgStyle"></div>
          
          <!-- 只有当有新文件需要裁剪时，或者即使是网络图片也想裁剪时显示 -->
          <!-- 这里逻辑：只要有 imgSrc 就允许裁剪 (包括网络图片，只要不跨域) -->
          <div 
            class="crop-box" 
            :style="cropBoxStyle"
            @mousedown="startDrag"
          >
            <div class="crop-view">
              <img :src="imgSrc" :style="cropViewImgStyle" draggable="false" />
            </div>
            <div class="crop-grid-v"></div>
            <div class="crop-grid-h"></div>
            <div class="crop-border"></div>
          </div>
        </div>

        <!-- 情况B：无图片 -->
        <div class="upload-stage" v-else @click="triggerSelect">
          <div class="upload-inner">
            <el-icon class="upload-icon"><Plus /></el-icon>
            <div class="upload-text">选择封面</div>
            <div class="upload-tip">支持 jpg/png/bmp，5M以内</div>
          </div>
        </div>

        <div class="tip" v-if="imgSrc">拖动调整显示区域</div>
      </div>

      <!-- 右侧预览 -->
      <div class="cropper-preview">
        <div class="preview-label">封面预览</div>
        <div class="preview-img-box">
          <div class="preview-inner" :style="previewStyle">
             <img v-if="imgSrc" :src="imgSrc" :style="previewImgStyle" />
             <!-- <div v-else class="empty-preview">预览</div> -->
          </div>
        </div>
        <div class="preview-size">180 x 180</div>
      </div>
    </div>

    <template #footer>
      <span class="dialog-footer">
        <el-button @click="triggerSelect">{{ imgSrc ? '重选' : '选择图片' }}</el-button>
        <!-- 只有当真正选择了新文件 (currentFile) 时才允许保存上传 -->
        <!-- 或者如果只是调整了网络图片的裁剪框也可以保存? 目前逻辑是必须有文件 -->
        <!-- 如果要支持裁剪网络图片并保存，后端需要支持 Base64 上传或 Blob 上传 -->
        <!-- 这里简单起见：只要 imgSrc 存在就允许点击保存，submit 内部判断 -->
        <el-button type="primary" :loading="loading" :disabled="!imgSrc" @click="submit">保存</el-button>
      </span>
    </template>
    
    <input type="file" ref="fileInputRef" style="display:none" accept="image/*" @change="onFileChange" />
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { uploadFile, updatePlaylist } from '@/api/modules/client'

const emit = defineEmits(['success'])

const visible = ref(false)
const loading = ref(false)
const imgSrc = ref('')
const fileInputRef = ref(null)
const currentFile = ref(null)
const currentPlaylistId = ref(null)

const CONTAINER_W = 320
const CONTAINER_H = 320

const imgState = reactive({ width: 0, height: 0, left: 0, top: 0, scale: 1 })
const cropState = reactive({ size: 200, x: 0, y: 0 })

// 打开弹窗：file 可为空，initialCoverUrl 可选
const open = (file, playlistId, initialCoverUrl) => {
  currentPlaylistId.value = playlistId
  if (file) {
    handleFile(file)
  } else {
    // 没传文件，清空 imgSrc，显示上传引导
    // 即使有 initialCoverUrl 也不显示，强制用户选择新图
    // 如果您希望显示当前封面但不裁剪，可以 uncomment 下面这行
    // if (initialCoverUrl) imgSrc.value = initialCoverUrl
    
    imgSrc.value = ''
    currentFile.value = null
  }
  visible.value = true
}

const triggerSelect = () => {
  fileInputRef.value.click()
}

const onFileChange = (e) => {
  const file = e.target.files[0]
  if (file) handleFile(file)
  e.target.value = ''
}

const handleFile = (file) => {
  // 🔥 5M 限制
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过 5M')
    return
  }

  currentFile.value = file
  const reader = new FileReader()
  reader.onload = (e) => {
    imgSrc.value = e.target.result
    // 图片加载逻辑统一由 @load="onImgLoad" 处理
  }
  reader.readAsDataURL(file)
}

// 图片加载完毕后初始化裁剪器
const onImgLoad = (e) => {
  const img = e.target
  initCropper(img)
}

const initCropper = (img) => {
  const nw = img.naturalWidth
  const nh = img.naturalHeight
  const scale = Math.min(CONTAINER_W / nw, CONTAINER_H / nh)
  
  imgState.scale = scale
  imgState.width = nw * scale
  imgState.height = nh * scale
  imgState.left = (CONTAINER_W - imgState.width) / 2
  imgState.top = (CONTAINER_H - imgState.height) / 2
  
  const minSide = Math.min(imgState.width, imgState.height)
  cropState.size = Math.floor(minSide * 0.8)
  cropState.x = (CONTAINER_W - cropState.size) / 2
  cropState.y = (CONTAINER_H - cropState.size) / 2
}

// 样式计算
const sourceImgStyle = computed(() => ({
  width: `${imgState.width}px`,
  height: `${imgState.height}px`,
  left: `${imgState.left}px`,
  top: `${imgState.top}px`,
  position: 'absolute'
}))

const cropBoxStyle = computed(() => ({
  width: `${cropState.size}px`,
  height: `${cropState.size}px`,
  left: `${cropState.x}px`,
  top: `${cropState.y}px`,
  zIndex: 10
}))

const cropViewImgStyle = computed(() => ({
  width: `${imgState.width}px`,
  height: `${imgState.height}px`,
  left: `${imgState.left - cropState.x}px`,
  top: `${imgState.top - cropState.y}px`,
  position: 'absolute'
}))

const previewStyle = computed(() => ({
  width: '180px',
  height: '180px',
  position: 'relative',
  overflow: 'hidden',
  border: '1px solid #eee'
}))

const previewImgStyle = computed(() => {
  if (!cropState.size) return {}
  const ratio = 180 / cropState.size
  return {
    width: `${imgState.width * ratio}px`,
    height: `${imgState.height * ratio}px`,
    left: `${(imgState.left - cropState.x) * ratio}px`,
    top: `${(imgState.top - cropState.y) * ratio}px`,
    position: 'absolute'
  }
})

// 拖拽
const preventDrag = (e) => e.preventDefault()
const startDrag = (e) => {
  e.preventDefault()
  const startX = e.clientX
  const startY = e.clientY
  const startCropX = cropState.x
  const startCropY = cropState.y
  
  const onMove = (evt) => {
    const dx = evt.clientX - startX
    const dy = evt.clientY - startY
    let nx = startCropX + dx
    let ny = startCropY + dy
    
    if (nx < imgState.left) nx = imgState.left
    if (ny < imgState.top) ny = imgState.top
    if (nx + cropState.size > imgState.left + imgState.width) nx = imgState.left + imgState.width - cropState.size
    if (ny + cropState.size > imgState.top + imgState.height) ny = imgState.top + imgState.height - cropState.size
    
    cropState.x = nx
    cropState.y = ny
  }
  const onUp = () => {
    document.removeEventListener('mousemove', onMove)
    document.removeEventListener('mouseup', onUp)
  }
  document.addEventListener('mousemove', onMove)
  document.addEventListener('mouseup', onUp)
}

const submit = async () => {
  if (!imgSrc.value) return
  loading.value = true
  
  try {
    const canvas = document.createElement('canvas')
    const size = 400
    canvas.width = size
    canvas.height = size
    const ctx = canvas.getContext('2d')
    
    const img = new Image()
    img.src = imgSrc.value
    await new Promise(resolve => img.onload = resolve)
    
    const scale = 1 / imgState.scale
    const sx = (cropState.x - imgState.left) * scale
    const sy = (cropState.y - imgState.top) * scale
    const sSize = cropState.size * scale
    
    ctx.drawImage(img, sx, sy, sSize, sSize, 0, 0, size, size)
    
    const blob = await new Promise(resolve => canvas.toBlob(resolve, 'image/jpeg', 0.9))
    const fileToUpload = new File([blob], 'cover.jpg', { type: 'image/jpeg' })
    
    const res = await uploadFile(fileToUpload)
    if (res.code === 200) {
      await updatePlaylist({
        id: currentPlaylistId.value,
        cover: res.data.url
      })
      ElMessage.success('封面更新成功')
      visible.value = false
      emit('success', res.data.url)
    } else {
      throw new Error(res.message)
    }
  } catch (e) {
    console.error(e)
    ElMessage.error(e.message || '操作失败，请重试')
  } finally {
    loading.value = false
  }
}

const handleClosed = () => {
  imgSrc.value = ''
  currentFile.value = null
}

defineExpose({ open })
</script>

<style scoped>
.cropper-layout {
  display: flex;
  padding: 20px;
  gap: 30px;
  justify-content: center;
}

.cropper-main { width: 320px; }

.cropper-stage {
  width: 320px; height: 320px;
  background: #000;
  position: relative;
  overflow: hidden;
  user-select: none;
  border-radius: 4px;
}

.upload-stage {
  width: 320px; height: 320px;
  background: #f5f5f5;
  border: 1px dashed #ccc;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
}
.upload-stage:hover { border-color: #c20c0c; background: #fff; }
.upload-inner { text-align: center; color: #666; }
.upload-icon { font-size: 36px; margin-bottom: 8px; color: #ccc; }
.upload-tip { font-size: 12px; color: #999; margin-top: 4px; }

.source-img { opacity: 0.4; pointer-events: none; display: block; }
.cropper-mask {
  position: absolute; top: 0; left: 0; width: 100%; height: 100%;
  background: rgba(0,0,0,0.3); pointer-events: none; z-index: 1;
}

.crop-box {
  position: absolute;
  cursor: move;
  overflow: hidden;
  z-index: 10;
  box-shadow: 0 0 0 1px rgba(255,255,255,0.6), 0 0 0 9999px rgba(0,0,0,0.5);
}

.crop-view { width: 100%; height: 100%; position: relative; overflow: hidden; }
.crop-view img { pointer-events: none; }

.crop-grid-v, .crop-grid-h {
  position: absolute; background: rgba(255,255,255,0.3); pointer-events: none;
}
.crop-grid-v { left: 33.3%; width: 33.3%; height: 100%; border-left: 1px solid rgba(255,255,255,0.3); border-right: 1px solid rgba(255,255,255,0.3); }
.crop-grid-h { top: 33.3%; height: 33.3%; width: 100%; border-top: 1px solid rgba(255,255,255,0.3); border-bottom: 1px solid rgba(255,255,255,0.3); }

.tip { margin-top: 10px; color: #999; font-size: 12px; text-align: center; }

.cropper-preview {
  width: 180px;
  display: flex;
  flex-direction: column;
  align-items: center;
}
.preview-label { margin-bottom: 10px; color: #333; font-weight: bold; }
.preview-img-box {
  width: 180px; height: 180px; background: #f5f5f5;
  display: flex; align-items: center; justify-content: center;
}
.empty-preview { color: #ccc; }
.preview-size { margin-top: 8px; color: #999; font-size: 12px; }
</style>