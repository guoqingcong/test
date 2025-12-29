<template>
  <div class="login-container">
    <div class="left-panel">
      <div class="bg-overlay"></div>
      <div class="content-layer">
        <div class="brand-box">
          <el-icon class="brand-icon"><Headset /></el-icon>
          <span class="brand-text">Melody Music</span>
        </div>
        <div class="text-box">
          <h1 class="main-title">欢迎回来</h1>
          <p class="sub-title">沉浸于纯粹的音乐世界，与知音相遇。</p>
        </div>
      </div>
      <div class="circle c1"></div>
      <div class="circle c2"></div>
    </div>

    <div class="right-panel">
      <div class="form-box">
        <h2 class="form-title">账号登录</h2>

        <el-tabs
          v-model="activeTab"
          class="custom-tabs"
          @tab-change="handleTabChange"
        >
          <el-tab-pane label="邮箱登录" name="email"></el-tab-pane>
          <el-tab-pane label="手机登录" name="phone"></el-tab-pane>
        </el-tabs>

        <el-form
          ref="loginFormRef"
          :model="form"
          :rules="rules"
          size="large"
          class="custom-form"
        >
          <el-form-item
            prop="email"
            v-if="activeTab === 'email'"
            key="email-item"
          >
            <el-input
              v-model="form.email"
              placeholder="请输入邮箱"
              :prefix-icon="Message"
              @focus="clearFieldError('email')"
            />
          </el-form-item>

          <el-form-item
            prop="phone"
            v-if="activeTab === 'phone'"
            key="phone-item"
          >
            <el-input
              v-model="form.phone"
              placeholder="请输入手机号"
              :prefix-icon="Iphone"
              maxlength="11"
              @focus="clearFieldError('phone')"
            />
          </el-form-item>

          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入密码"
              show-password
              :prefix-icon="Lock"
              @keyup.enter="handleLogin"
              @focus="clearFieldError('password')"
            />
          </el-form-item>

          <div class="tools-row">
            <el-checkbox
              v-model="form.rememberMe"
              class="remember-checkbox"
              @change="handleRememberChange"
              >记住我</el-checkbox
            >
            <router-link to="/forgot-password" class="forgot-text"
              >忘记密码？</router-link
            >
          </div>

          <el-form-item prop="agreement" class="agreement-item">
            <el-checkbox
              v-model="form.agreement"
              @change="clearFieldError('agreement')"
            >
              我已阅读并同意 <span class="link-text">《用户协议》</span> 与
              <span class="link-text">《隐私政策》</span>
            </el-checkbox>
          </el-form-item>

          <el-button
            type="primary"
            class="submit-btn"
            :loading="loading"
            @click="handleLogin"
            round
          >
            登 录
          </el-button>

          <div class="footer-link">
            <span>还没有账号？</span>
            <span class="go-register" @click="$router.push('/register')"
              >立即注册</span
            >
          </div>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { Message, Iphone, Lock, Headset } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { loginApi, getUserInfo } from '@/api/modules/auth'
import { useUserStore } from '@/store/userStore'

const router = useRouter()
const loginFormRef = ref(null)
const loading = ref(false)
const activeTab = ref('email')
const userStore = useUserStore()

const form = reactive({
  email: '',
  phone: '',
  password: '',
  agreement: false,
  rememberMe: false, // 记住我状态
})

// 页面加载时读取记住的账号（兼容空白与空字符串）
onMounted(() => {
  const raw = localStorage.getItem('remember_account')
  const savedAccount = raw ? raw.trim() : ''
  if (savedAccount) {
    // 简单的判断：包含@是邮箱，否则是手机
    if (savedAccount.includes('@')) {
      activeTab.value = 'email'
      form.email = savedAccount
    } else {
      activeTab.value = 'phone'
      form.phone = savedAccount
    }
    form.rememberMe = true
  }
})

// 🔥 修复点 2：Tab 切换处理
const handleTabChange = () => {
  // 清空输入框内容
  form.email = ''
  form.phone = ''
  form.password = ''
  // 注意：不要清空 rememberMe 和 agreement，保持用户选择

  // 使用 setTimeout 确保 DOM 更新后彻底清除红字
  setTimeout(() => {
    if (loginFormRef.value) {
      loginFormRef.value.clearValidate()
    }
  }, 0)
}

// 聚焦清除报错
const clearFieldError = (field) => {
  if (loginFormRef.value) loginFormRef.value.clearValidate(field)
}

// 记住我切换处理：勾选时立即保存当前账号（如果有），取消勾选时移除
const handleRememberChange = (checked) => {
  const accountVal = activeTab.value === 'email' ? form.email : form.phone
  const acct = accountVal ? String(accountVal).trim() : ''
  if (checked) {
    if (!acct) {
      ElMessage.warning('请先输入账号再勾选记住我')
      // 取消勾选以避免误导
      form.rememberMe = false
      return
    }
    localStorage.setItem('remember_account', acct)
  } else {
    localStorage.removeItem('remember_account')
  }
}

const rules = computed(() => {
  const baseRules = {
    password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
    agreement: [
      {
        validator: (rule, val, cb) =>
          val ? cb() : cb(new Error('请先勾选协议')),
        trigger: 'change',
      },
    ],
  }

  if (activeTab.value === 'email') {
    return {
      ...baseRules,
      email: [
        { required: true, message: '请输入邮箱', trigger: 'blur' },
        { type: 'email', message: '格式错误', trigger: 'blur' },
      ],
    }
  } else {
    return {
      ...baseRules,
      phone: [
        { required: true, message: '请输入手机号', trigger: 'blur' },
        { pattern: /^1[3-9]\d{9}$/, message: '格式错误', trigger: 'blur' },
      ],
    }
  }
})

const handleLogin = async () => {
  if (!loginFormRef.value) return

  await loginFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        const accountVal = activeTab.value === 'email' ? form.email : form.phone

        // 1. 执行登录，获取 Token
        const res = await loginApi({
          account: accountVal,
          password: form.password,
          type: activeTab.value,
        })
        console.log("login",res);
        

        const token = res.data
        
        // 2. 🔥 必须先存 Token 到 localStorage
        // 否则下一步调用 getUserInfo 时，拦截器读不到 Token，会报 401
        localStorage.setItem('token', token)
        console.log("token",token);
        

        // 3. 🔥 紧接着调用获取用户信息接口
        const infoRes = await getUserInfo()
        console.log("用户信息",infoRes);
        
        const userInfo = infoRes.data

        // 4. 更新 Pinia Store (同时存 Token 和 UserInfo)
        userStore.login(token, userInfo)

        ElMessage.success('登录成功')

        // 5. 处理记住我 (保持不变)
        const acct = accountVal ? String(accountVal).trim() : ''
        if (form.rememberMe && acct) {
          localStorage.setItem('remember_account', acct)
        } else {
          localStorage.removeItem('remember_account')
        }

        // 6. 跳转首页
        router.push('/home')
        
      } catch (error) {
        console.error(error)
        // 如果获取用户信息失败，可能需要清除 token 防止脏状态
        localStorage.removeItem('token')
      } finally {
        loading.value = false
      }
    }
  })
}
</script>

<style scoped>
/* 样式复用 Register.vue */
.login-container {
  display: flex;
  width: 100vw;
  height: 100vh;
  background: #fff;
  overflow: hidden;
}
.left-panel {
  flex: 1.2;
  position: relative;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
}
.bg-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  opacity: 0.1;
  /* background: url('@/assets/bg-music.png') center/cover; */
}
.content-layer {
  position: relative;
  z-index: 10;
  text-align: center;
}
.brand-box {
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 20px;
  font-size: 24px;
  font-weight: bold;
}
.brand-icon {
  margin-right: 10px;
  font-size: 32px;
}
.main-title {
  font-size: 48px;
  margin: 0 0 15px 0;
  letter-spacing: 2px;
}
.sub-title {
  font-size: 18px;
  opacity: 0.85;
}
.circle {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.1);
  backdrop-filter: blur(8px);
}
.c1 {
  width: 300px;
  height: 300px;
  top: -60px;
  left: -60px;
}
.c2 {
  width: 180px;
  height: 180px;
  bottom: 40px;
  right: 40px;
}

.right-panel {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  z-index: 100;
}
.form-box {
  width: 80%;
  max-width: 400px;
}
.form-title {
  font-size: 28px;
  color: #333;
  margin-bottom: 20px;
  font-weight: 600;
}
.custom-tabs {
  margin-bottom: 15px;
}
:deep(.el-tabs__nav-wrap::after) {
  height: 1px;
  background: #eee;
}
:deep(.el-tabs__active-bar) {
  background: #667eea;
}
:deep(.el-tabs__item.is-active) {
  color: #667eea;
}

/* 工具行样式调整 */
.tools-row {
  display: flex;
  justify-content: space-between; /* 两端对齐：左边记住我，右边忘记密码 */
  align-items: center;
  margin-bottom: 0;
  font-size: 12px;
}
.remember-checkbox :deep(.el-checkbox__label) {
  font-size: 12px;
  color: #606266;
}
.forgot-text {
  color: #999;
  text-decoration: none;
}
.forgot-text:hover {
  color: #667eea;
}

.agreement-item {
  margin-bottom: 5px;
}
.agreement-item :deep(.el-checkbox__label) {
  font-size: 12px;
  color: #606266;
}
.link-text {
  color: #667eea;
  cursor: pointer;
}

.submit-btn {
  width: 100%;
  height: 46px;
  font-size: 16px;
  background: linear-gradient(90deg, #667eea 0%, #764ba2 100%);
  border: none;
  margin-top: 15px;
}
.submit-btn:hover {
  opacity: 0.9;
  transform: translateY(-1px);
}

.footer-link {
  margin-top: 20px;
  display: flex;
  justify-content: center;
  align-items: center;
  font-size: 14px;
  color: #666;
}
.go-register {
  color: #667eea;
  font-weight: 600;
  margin-left: 5px;
  cursor: pointer;
}
.go-register:hover {
  text-decoration: underline;
}

@media (max-width: 768px) {
  .left-panel {
    display: none;
  }
  .form-box {
    width: 90%;
  }
}
</style>
