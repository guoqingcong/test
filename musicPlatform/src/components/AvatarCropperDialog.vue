<template>
  <el-dialog 
    v-model="visible" 
    title="编辑头像" 
    width="600px" 
    :close-on-click-modal="false"
    append-to-body
    class="avatar-cropper-dialog"
    @closed="handleClosed"
  >
    <div class="cropper-layout">
      <div class="cropper-main">
        <div class="cropper-stage" v-if="imgSrc" ref="stageRef" @mousedown.self="preventDrag">
          <img :src="imgSrc" class="source-img" :style="sourceImgStyle" draggable="false" @load="onImgLoad" />
          <div class="cropper-mask" :style="sourceImgStyle"></div>
          
          <div 
            class="crop-box circle" 
            :style="cropBoxStyle"
            @mousedown="startDrag"
          >
            <div class="crop-view">
              <img :src="imgSrc" :style="cropViewImgStyle" draggable="false" />
            </div>
            <div class="crop-border-circle"></div>
          </div>
        </div>

        <div class="upload-stage" v-else @click="triggerSelect">
          <div class="upload-inner">
            <el-icon class="upload-icon"><Plus /></el-icon>
            <div class="upload-text">选择图片</div>
            <div class="upload-tip">支持 jpg/png，2M以内</div>
          </div>
        </div>

        <div class="tip" v-if="imgSrc">拖动调整头像显示区域</div>
      </div>

      <div class="cropper-preview">
        <div class="preview-label">头像预览</div>
        <div class="preview-img-box">
          <div class="preview-inner circle" :style="previewStyle">
             <img v-if="imgSrc" :src="imgSrc" :style="previewImgStyle" />
             <div v-else class="empty-preview">预览</div>
          </div>
        </div>
        <div class="preview-size">180 x 180</div>
      </div>
    </div>

    <template #footer>
      <span class="dialog-footer">
        <el-button @click="triggerSelect">{{ imgSrc ? '重选图片' : '选择图片' }}</el-button>
        <el-button type="primary" :loading="loading" :disabled="!imgSrc" @click="submit">保存头像</el-button>
      </span>
    </template>
    
    <input type="file" ref="fileInputRef" style="display:none" accept="image/*" @change="onFileChange" />
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { uploadFile } from '@/api/modules/client'

const emit = defineEmits(['success'])

const visible = ref(false)
const loading = ref(false)
const imgSrc = ref('')
const fileInputRef = ref(null)
const currentUserId = ref(null)

const CONTAINER_W = 320
const CONTAINER_H = 320

// 图片状态：控制缩放和偏移
const imgState = reactive({ width: 0, height: 0, left: 0, top: 0, scale: 1 })
// 裁剪框状态：位置和大小
const cropState = reactive({ size: 200, x: 0, y: 0 })

/**
 * 打开弹窗
 * @param {File} file 初始选中的文件（可选）
 * @param {Long} userId 当前用户ID
 */
const open = (file, userId) => {
  currentUserId.value = userId
  if (file) {
    handleFile(file)
  } else {
    imgSrc.value = ''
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
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.warning('头像大小不能超过 2M')
    return
  }
  const reader = new FileReader()
  reader.onload = (e) => {
    imgSrc.value = e.target.result
  }
  reader.readAsDataURL(file)
}

// 图片加载后初始化裁剪框位置
const onImgLoad = (e) => {
  const img = e.target
  const nw = img.naturalWidth
  const nh = img.naturalHeight
  const scale = Math.min(CONTAINER_W / nw, CONTAINER_H / nh)
  
  imgState.scale = scale
  imgState.width = nw * scale
  imgState.height = nh * scale
  imgState.left = (CONTAINER_W - imgState.width) / 2
  imgState.top = (CONTAINER_H - imgState.height) / 2
  
  // 初始裁剪框取图片短边的 80%
  const minSide = Math.min(imgState.width, imgState.height)
  cropState.size = Math.floor(minSide * 0.8)
  cropState.x = (CONTAINER_W - cropState.size) / 2
  cropState.y = (CONTAINER_H - cropState.size) / 2
}

// --- 样式计算逻辑 ---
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
  overflow: 'hidden'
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

// --- 拖拽逻辑 ---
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
    
    // 边界限制：不能超出图片显示范围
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

/**
 * 核心：使用 Canvas 按照裁剪坐标绘制图片并上传
 */
const submit = async () => {
  if (!imgSrc.value) return
  loading.value = true
  
  try {
    const canvas = document.createElement('canvas')
    const size = 300 // 最终生成的头像尺寸
    canvas.width = size
    canvas.height = size
    const ctx = canvas.getContext('2d')
    
    const img = new Image()
    img.src = imgSrc.value
    await new Promise(resolve => img.onload = resolve)
    
    // 计算缩放比，将裁剪框坐标映射回图片原始尺寸
    const scale = 1 / imgState.scale
    const sx = (cropState.x - imgState.left) * scale
    const sy = (cropState.y - imgState.top) * scale
    const sSize = cropState.size * scale
    
    // 在 Canvas 上绘制
    ctx.drawImage(img, sx, sy, sSize, sSize, 0, 0, size, size)
    
    // 转为 Blob 并上传
    const blob = await new Promise(resolve => canvas.toBlob(resolve, 'image/jpeg', 0.9))
    const fileToUpload = new File([blob], 'avatar.jpg', { type: 'image/jpeg' })
    
    const res = await uploadFile(fileToUpload)
    if (res.code === 200) {
      // 上传成功，将新 URL 传回给父组件
      const avatarUrl = res.data.url || res.data
      visible.value = false
      emit('success', avatarUrl)
    }
  } catch (e) {
    console.error(e)
    ElMessage.error('头像上传失败，请重试')
  } finally {
    loading.value = false
  }
}

const handleClosed = () => {
  imgSrc.value = ''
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

.source-img { opacity: 0.4; pointer-events: none; display: block; }
.cropper-mask {
  position: absolute; top: 0; left: 0; width: 100%; height: 100%;
  background: rgba(0,0,0,0.3); pointer-events: none; z-index: 1;
}

/* 裁剪框的核心样式 */
.crop-box {
  position: absolute;
  cursor: move;
  overflow: hidden;
  z-index: 10;
  /* 🔥 通过 box-shadow 实现外围阴影，并通过 circle 类名实现圆形视觉 */
  box-shadow: 0 0 0 9999px rgba(0,0,0,0.5); 
}

/* 圆形裁剪框特有样式 */
.crop-box.circle {
  border-radius: 50%;
  border: 2px solid rgba(255,255,255,0.8);
}

.crop-view { width: 100%; height: 100%; position: relative; overflow: hidden; }
.crop-view img { pointer-events: none; }

.tip { margin-top: 10px; color: #999; font-size: 12px; text-align: center; }

.cropper-preview {
  width: 180px;
  display: flex;
  flex-direction: column;
  align-items: center;
}
.preview-label { margin-bottom: 15px; color: #333; font-weight: bold; }
.preview-img-box {
  width: 180px; height: 180px; background: #f5f5f5;
  display: flex; align-items: center; justify-content: center;
}

/* 圆形预览图 */
.preview-inner.circle {
  border-radius: 50%;
  border: 1px solid #ddd;
  background: #fff;
}

.empty-preview { color: #ccc; }
.preview-size { margin-top: 10px; color: #999; font-size: 12px; }
</style>