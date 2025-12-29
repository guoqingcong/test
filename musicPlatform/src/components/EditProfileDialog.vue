<template>
  <el-dialog v-model="visible" title="编辑个人资料" width="500px" destroy-on-close>
    <el-form :model="form" label-width="80px" v-loading="loading">
      
      <el-form-item label="头像">
        <el-upload
          class="avatar-uploader"
          action="#"
          :auto-upload="false"
          :show-file-list="false"
          :on-change="handleFileChange"
        >
          <img v-if="previewUrl || form.avatar" 
               :src="previewUrl || form.avatar" 
               class="preview-img" />
          <el-icon v-else class="uploader-icon"><Plus /></el-icon>
        </el-upload>
        <div class="tip-text">支持 JPG/PNG，尺寸不超过 2MB</div>
      </el-form-item>

      <el-form-item label="昵称">
        <el-input v-model="form.nickname" maxlength="20" show-word-limit />
      </el-form-item>

      <el-form-item label="性别">
        <el-radio-group v-model="form.gender">
          <el-radio :label="1">男</el-radio>
          <el-radio :label="0">女</el-radio>
          <el-radio :label="2">保密</el-radio>
        </el-radio-group>
      </el-form-item>

      <el-form-item label="个人介绍">
        <el-input v-model="form.intro" type="textarea" :rows="3" placeholder="介绍一下你自己" />
      </el-form-item>

      <!-- <el-form-item label="地区">
        <el-input v-model="form.location" placeholder="例如：河南 - 开封" />
      </el-form-item> -->
    </el-form>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="loading" @click="handleSubmit">保存修改</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { uploadFile, updateUserInfo } from '@/api/modules/client' // 引入你已有的接口
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/userStore'

const visible = ref(false)
const loading = ref(false)
const selectedFile = ref(null)   // 存储待上传的 File 对象
const previewUrl = ref('')      // 存储本地预览的 Blob URL
const userStore = useUserStore()

const form = reactive({
  nickname: '',
  avatar: '',
  gender: 0,
  intro: '',
  // location: '' 后端没有 location 字段
})

// 1. 打开弹窗
const open = (currentUser) => {
  Object.assign(form, JSON.parse(JSON.stringify(currentUser)))
  selectedFile.value = null
  previewUrl.value = ''
  visible.value = true
}

// 2. 选择文件后的回调 (不直接上传)
const handleFileChange = (uploadFile) => {
  const rawFile = uploadFile.raw
  // 简单校验
  if (rawFile.size / 1024 / 1024 > 2) {
    return ElMessage.error('图片不能超过 2MB!')
  }
  
  selectedFile.value = rawFile
  // 生成本地预览地址
  previewUrl.value = URL.createObjectURL(rawFile)
}

// 3. 提交逻辑
const handleSubmit = async () => {
  if (!form.nickname) return ElMessage.warning('昵称不能为空')
  
  loading.value = true
  try {
    // 🔥 第一步：如果有新选的文件，先调用你之前的 uploadFile 接口
    if (selectedFile.value) {
      const res = await uploadFile(selectedFile.value)
      // 根据你的 uploadFile 返回结构获取 URL
      // 兼容两种可能：res.data.url 或 res.data
      form.avatar = res.data.url || res.data
    }

    // 🔥 第二步：提交整个表单到后端更新用户信息
    await updateUserInfo(form)
    userStore.setUserInfo(form)
    
    ElMessage.success('个人资料已更新')
    visible.value = false
    emit('refresh') // 通知父组件刷新页面
  } catch (error) {
    console.error('更新失败:', error)
  } finally {
    loading.value = false
  }
}

const emit = defineEmits(['refresh'])
defineExpose({ open })
</script>

<style scoped>
.avatar-uploader {
  width: 100px; height: 100px;
  border: 1px dashed #d9d9d9;
  border-radius: 50%;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  display: flex; justify-content: center; align-items: center;
}
.avatar-uploader:hover { border-color: #409eff; }
.preview-img { width: 100px; height: 100px; border-radius: 50%; object-fit: cover; }
.uploader-icon { font-size: 28px; color: #8c939d; }
.tip-text { font-size: 12px; color: #999; margin-top: 8px; }
</style>