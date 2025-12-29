<template>
  <div class="register-container">
    <div class="left-panel">
      <div class="bg-overlay"></div>
      <div class="content-layer">
        <div class="brand-box">
          <el-icon class="brand-icon"><Headset /></el-icon>
          <span class="brand-text">Melody Music</span>
        </div>
        <div class="text-box">
          <h1 class="main-title">无音乐，不青春</h1>
          <p class="sub-title">加入我们，开始你的专属音乐旅程。</p>
        </div>
      </div>
      <div class="circle c1"></div>
      <div class="circle c2"></div>
    </div>

    <div class="right-panel">
      <div class="form-box">
        <h2 class="form-title">欢迎加入</h2>

        <el-tabs
          v-model="activeTab"
          class="custom-tabs"
          @tab-change="handleTabChange"
        >
          <el-tab-pane label="邮箱注册" name="email"></el-tab-pane>
          <el-tab-pane label="手机号注册" name="phone"></el-tab-pane>
        </el-tabs>

        <el-form
          ref="registerFormRef"
          :model="form"
          :rules="rules"
          size="large"
          class="custom-form"
          status-icon
        >
          <el-form-item
            prop="email"
            v-if="activeTab === 'email'"
            key="email-item"
          >
            <el-input
              v-model="form.email"
              placeholder="请输入您的邮箱地址"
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
              placeholder="请输入11位手机号码"
              :prefix-icon="Iphone"
              maxlength="11"
              @focus="clearFieldError('phone')"
            />
          </el-form-item>

          <el-form-item prop="code">
            <div class="code-flex">
              <el-input
                v-model="form.code"
                placeholder="6位验证码"
                :prefix-icon="Key"
                maxlength="6"
                style="flex: 1; margin-right: 12px"
                @focus="clearFieldError('code')"
              />
              <el-button
                type="primary"
                plain
                class="code-btn"
                :disabled="timer > 0"
                @click="sendCode"
              >
                {{ timer > 0 ? `${timer}s 后重试` : '获取验证码' }}
              </el-button>
            </div>
          </el-form-item>

          <el-form-item
            prop="password"
            :class="{
              'showing-bar': form.password,
              'hide-error-msg':
                form.password && !checkPasswordRule(form.password),
            }"
          >
            <el-input
              v-model="form.password"
              type="password"
              placeholder="8-16位，含数字/字母/字符至少2种"
              show-password
              :prefix-icon="Lock"
              @focus="clearFieldError('password')"
            />
          </el-form-item>

          <div class="password-feedback" v-show="form.password">
            <div class="bars-container">
              <div
                class="bar-segment"
                :class="{ active: strengthLevel >= 1, [strengthClass]: true }"
              ></div>
              <div
                class="bar-segment"
                :class="{ active: strengthLevel >= 2, [strengthClass]: true }"
              ></div>
              <div
                class="bar-segment"
                :class="{ active: strengthLevel >= 3, [strengthClass]: true }"
              ></div>
            </div>
            <span class="feedback-text" :style="{ color: feedbackColor }">
              {{ feedbackText }}
            </span>
          </div>

          <el-form-item prop="confirmPassword">
            <el-input
              v-model="form.confirmPassword"
              type="password"
              placeholder="请再次确认密码"
              show-password
              :prefix-icon="CircleCheck"
              @focus="clearFieldError('confirmPassword')"
            />
          </el-form-item>

          <div class="tools-row">
            <el-form-item prop="agreement" class="agreement-item">
              <el-checkbox
                v-model="form.agreement"
                @change="clearFieldError('agreement')"
              >
                我已阅读并同意 <span class="link-text">《用户协议》</span>
              </el-checkbox>
            </el-form-item>

            <router-link to="/forgot-password" class="forgot-text"
              >忘记密码？</router-link
            >
          </div>

          <el-button
            type="primary"
            class="submit-btn"
            :loading="loading"
            @click="handleRegister"
            round
          >
            立即注册
          </el-button>

          <div class="footer-link">
            <span>已有账号？</span>
            <router-link to="/login" class="go-login">去登录</router-link>
          </div>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onBeforeUnmount } from 'vue'
import {
  Message,
  Key,
  Lock,
  Headset,
  Iphone,
  CircleCheck,
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { registerApi, sendCodeApi } from '@/api/modules/auth' // 引入你的API

const router = useRouter()
const registerFormRef = ref(null)
const loading = ref(false)
const activeTab = ref('email')

// 定时器状态管理
const timer = ref(0)
let intervalId = null // 🔥 新增：用于存储定时器ID，方便清理

const form = reactive({
  email: '',
  phone: '',
  code: '',
  password: '',
  confirmPassword: '',
  agreement: false,
})

/* ------------------------------------------------------
   生命周期与清理逻辑
------------------------------------------------------ */
// 🔥 防止组件销毁后定时器还在跑
onBeforeUnmount(() => {
  if (intervalId) {
    clearInterval(intervalId)
    intervalId = null
  }
})

// 清理并重置定时器
const stopTimer = () => {
  if (intervalId) {
    clearInterval(intervalId)
    intervalId = null
  }
  timer.value = 0
}

const handleTabChange = () => {
  // 1. 清空数据
  form.email = ''
  form.phone = ''
  form.code = ''
  form.password = ''
  form.confirmPassword = ''

  // 2. 🔥 停止并重置定时器 (防止两个Tab共用或冲突)
  stopTimer()

  // 3. 移除校验
  setTimeout(() => {
    if (registerFormRef.value) {
      registerFormRef.value.clearValidate()
    }
  }, 0)
}

/* ------------------------------------------------------
   API与发送验证码
------------------------------------------------------ */
const sendCode = async () => {
  const targetField = activeTab.value === 'email' ? 'email' : 'phone'
  if (!form[targetField]) {
    // 如果为空，触发校验让它飘红
    return registerFormRef.value.validateField(targetField)
  }

  try {
    // 1. 先校验格式是否正确
    await registerFormRef.value.validateField(targetField)
    
    
    // 2. 发送请求
    await sendCodeApi(form[targetField], 'register')
    ElMessage.success('验证码已发送')

    // 3. 🔥 启动定时器 (先清空旧的)
    if (intervalId) clearInterval(intervalId)
    timer.value = 60
    intervalId = setInterval(() => {
      timer.value--
      if (timer.value <= 0) {
        stopTimer() // 倒计时结束自动清理
      }
    }, 1000)
  } catch (error) {
    // 校验失败或API报错，不做处理（拦截器或Validator已处理）
  }
}

const handleRegister = async () => {
  if (!registerFormRef.value) return
  await registerFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        await registerApi(form)
        ElMessage.success('注册成功')
        router.push('/login')
      } catch (e) {
        // 错误处理
      } finally {
        loading.value = false
      }
    }
  })
}

/* ------------------------------------------------------
   密码规则与校验
------------------------------------------------------ */
const checkPasswordRule = (val) => {
  if (!val) return false
  if (val.length < 8 || val.length > 16) return false
  let types = 0
  if (/[a-zA-Z]/.test(val)) types++
  if (/[0-9]/.test(val)) types++
  if (/[^a-zA-Z0-9]/.test(val)) types++
  return types >= 2
}

const strengthLevel = computed(() => {
  const val = form.password
  if (!checkPasswordRule(val)) return 0
  let types = 0
  if (/[a-zA-Z]/.test(val)) types++
  if (/[0-9]/.test(val)) types++
  if (/[^a-zA-Z0-9]/.test(val)) types++
  if (types === 3) return 3
  return 2
})

const strengthClass = computed(() => {
  if (strengthLevel.value === 2) return 'medium'
  if (strengthLevel.value === 3) return 'strong'
  return ''
})

const feedbackText = computed(() => {
  const val = form.password
  if (!val) return ''
  if (val.length < 8 || val.length > 16) return '长度需8-16位'
  let types = 0
  if (/[a-zA-Z]/.test(val)) types++
  if (/[0-9]/.test(val)) types++
  if (/[^a-zA-Z0-9]/.test(val)) types++
  if (types < 2) return '需含数字/字母/字符至少2种'
  return ['', '', '中', '强'][strengthLevel.value]
})

const feedbackColor = computed(() => {
  if (strengthLevel.value === 0) return '#F56C6C'
  return ['#909399', '#909399', '#E6A23C', '#67C23A'][strengthLevel.value]
})

// --- Rules ---
const validatePassword = (rule, value, callback) => {
  if (!value) return callback(new Error('请输入密码'))
  if (checkPasswordRule(value)) callback()
  else callback(new Error('格式错误'))
}
const validateConfirmPass = (rule, value, callback) => {
  if (value === '') callback(new Error('请再次输入密码'))
  else if (value !== form.password) callback(new Error('两次密码不一致'))
  else callback()
}

const rules = computed(() => {
  const baseRules = {
    code: [{ required: true, message: '请输入验证码', trigger: 'blur' }],
    password: [{ validator: validatePassword, trigger: ['blur', 'change'] }],
    confirmPassword: [{ validator: validateConfirmPass, trigger: 'blur' }],
    agreement: [
      {
        validator: (rule, val, cb) =>
          val ? cb() : cb(new Error('请勾选协议')),
        trigger: 'change',
      },
    ],
  }

  if (activeTab.value === 'email') {
    return {
      ...baseRules,
      email: [
        { required: true, message: '请输入邮箱', trigger: 'blur' },
        { type: 'email', message: '格式不正确', trigger: 'blur' },
      ],
    }
  } else {
    return {
      ...baseRules,
      phone: [
        { required: true, message: '请输入手机号', trigger: 'blur' },
        { pattern: /^1[3-9]\d{9}$/, message: '格式不正确', trigger: 'blur' },
      ],
    }
  }
})

const clearFieldError = (field) => {
  if (registerFormRef.value) registerFormRef.value.clearValidate(field)
}
</script>

<style scoped>
/* 布局 (亮色渐变风) */
.register-container {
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
  font-size: 52px;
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
  background: #fff;
  /* 修复：加这两行 */
  position: relative; 
  z-index: 100; /* 确保它在最上层，不被左侧背景遮挡 */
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
.code-flex {
  display: flex;
  width: 100%;
  align-items: center;
}
.code-btn {
  width: 110px;
}

/* 动态下边距 */
.el-form-item.showing-bar {
  margin-bottom: 4px !important;
}
/* 条件隐藏错误字 */
.hide-error-msg :deep(.el-form-item__error) {
  display: none !important;
}

/* 强度条 */
.password-feedback {
  display: flex;
  align-items: center;
  margin-bottom: 10px;
  height: 20px;
}
.bars-container {
  flex: 1;
  display: flex;
  gap: 6px;
  height: 4px;
}
.bar-segment {
  flex: 1;
  background: #eee;
  border-radius: 2px;
  transition: background-color 0.3s;
}
.bar-segment.active.medium {
  background: #e6a23c;
}
.bar-segment.active.strong {
  background: #67c23a;
}
.feedback-text {
  margin-left: 12px;
  font-size: 12px;
  font-weight: bold;
  white-space: nowrap;
  min-width: 50px;
  text-align: right;
  transition: color 0.3s;
}

/* 底部工具栏 */
.tools-row {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  font-size: 12px;
  margin-bottom: 0;
}
.agreement-item {
  margin-bottom: 0 !important;
}
.agreement-item :deep(.el-checkbox__label) {
  font-size: 12px;
  color: #606266;
}
.link-text {
  color: #667eea;
  cursor: pointer;
}
.forgot-text {
  color: #999;
  text-decoration: none;
  font-size: 12px;
  margin-top: 8px;
}
.forgot-text:hover {
  color: #667eea;
}

.footer-link {
  margin-top: 15px;
  text-align: center;
  font-size: 14px;
  color: #666;
}
.go-login {
  color: #667eea;
  text-decoration: none;
  font-weight: bold;
  margin-left: 5px;
}
.submit-btn {
  width: 100%;
  height: 46px;
  font-size: 16px;
  background: linear-gradient(90deg, #667eea 0%, #764ba2 100%);
  border: none;
  margin-top: 20px;
}
.submit-btn:hover {
  opacity: 0.9;
  transform: translateY(-1px);
}

:deep(.el-form-item.is-success .el-input__wrapper) {
  box-shadow: 0 0 0 1px #67c23a inset !important;
}
:deep(.el-form-item.is-success .el-input__validateIcon) {
  color: #67c23a;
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
