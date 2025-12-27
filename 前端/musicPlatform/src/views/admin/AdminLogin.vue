<template>
  <div class="admin-login-bg">
    <div class="login-card">
      <div class="header">
        <img src="@/assets/images/logo.png" class="logo" />
        <h2 class="title">音乐平台 · 运营管理中心</h2>
      </div>
      
      <el-form :model="form" :rules="rules" ref="formRef" size="large">
        <el-form-item prop="username">
          <el-input 
            v-model="form.username" 
            placeholder="管理员账号" 
            :prefix-icon="User"
          />
        </el-form-item>
        
        <el-form-item prop="password">
          <el-input 
            v-model="form.password" 
            type="password" 
            placeholder="密码" 
            show-password
            :prefix-icon="Lock"
            @keyup.enter="handleLogin"
          />
        </el-form-item>

        <el-button 
          type="primary" 
          class="login-btn" 
          :loading="loading" 
          @click="handleLogin"
        >
          登 录 系 统
        </el-button>
      </el-form>
      
      <div class="footer">
        © 2025 Melody Music Platform Operation System
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { User, Lock } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import axios from '@/utils/request' // 假设 request 已经封装好

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)

const form = reactive({
  username: 'admin', // 默认填好，陈建国测试
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const handleLogin = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        // 请求后台登录接口
        const res = await axios.post('/admin/auth/login', form)
        
        // 存储 Token (建议和前台区分 key，比如 admin_token)
        localStorage.setItem('admin_token', res.data)
        ElMessage.success('登录成功')
        
        // 跳转到后台仪表盘
        router.push('/admin/dashboard')
      } finally {
        loading.value = false
      }
    }
  })
}
</script>

<style scoped>
.admin-login-bg {
  width: 100vw;
  height: 100vh;
  background: #2d3a4b; /* 深色商务背景 */
  display: flex;
  justify-content: center;
  align-items: center;
}

.login-card {
  width: 420px;
  background: #fff;
  padding: 40px;
  border-radius: 4px;
  box-shadow: 0 2px 12px 0 rgba(0,0,0,0.1);
}

.header {
  text-align: center;
  margin-bottom: 30px;
}
.logo { width: 50px; height: 50px; margin-bottom: 10px; }
.title { font-size: 22px; color: #333; font-weight: 600; }

.login-btn { width: 100%; font-weight: bold; letter-spacing: 1px; }
.footer { margin-top: 20px; text-align: center; color: #999; font-size: 12px; }
</style>