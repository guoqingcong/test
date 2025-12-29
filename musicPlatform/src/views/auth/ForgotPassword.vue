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
          <h1 class="main-title">找回密码</h1>
          <p class="sub-title">验证身份后，即可设置新的登录密码。</p>
        </div>
      </div>
      <div class="circle c1"></div>
      <div class="circle c2"></div>
    </div>

    <div class="right-panel">
      <div class="form-box">
        <h2 class="form-title">重置密码</h2>

        <el-tabs
          v-model="activeTab"
          class="custom-tabs"
          @tab-change="handleTabChange"
        >
          <el-tab-pane label="邮箱找回" name="email"></el-tab-pane>
          <el-tab-pane label="手机找回" name="phone"></el-tab-pane>
        </el-tabs>

        <el-form
          ref="resetFormRef"
          :model="form"
          :rules="rules"
          size="large"
          class="custom-form"
          status-icon
        >
          <el-form-item
            prop="target"
            v-if="activeTab === 'email'"
            key="email-target"
          >
            <el-input
              v-model="form.target"
              placeholder="请输入注册邮箱"
              :prefix-icon="Message"
              @focus="clearFieldError('target')"
            />
          </el-form-item>

          <el-form-item
            prop="target"
            v-if="activeTab === 'phone'"
            key="phone-target"
          >
            <el-input
              v-model="form.target"
              placeholder="请输入注册手机号"
              :prefix-icon="Iphone"
              @focus="clearFieldError('target')"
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
                {{ timer > 0 ? `${timer}s` : '获取验证码' }}
              </el-button>
            </div>
          </el-form-item>

          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="新密码 (8-16位，含2种字符)"
              show-password
              :prefix-icon="Lock"
              @focus="clearFieldError('password')"
            />
          </el-form-item>

          <el-button
            type="primary"
            class="submit-btn"
            :loading="loading"
            @click="handleReset"
            round
          >
            确认重置
          </el-button>

          <div class="footer-link">
            <span class="go-login" @click="$router.push('/login')"
              >返回登录</span
            >
          </div>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onBeforeUnmount } from 'vue'
import { Message, Iphone, Key, Lock, Headset } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { sendCodeApi, resetPasswordApi } from '@/api//modules/auth'

const router = useRouter()
const resetFormRef = ref(null)
const loading = ref(false)
const activeTab = ref('email')
const timer = ref(0)
let intervalId = null

const form = reactive({
  target: '',
  code: '',
  password: '',
})

// 生命周期清理
onBeforeUnmount(() => {
  if (intervalId) clearInterval(intervalId)
})

// 🔥 修复点：Tab 切换处理
const handleTabChange = () => {
  form.target = ''
  form.code = ''
  form.password = ''

  // 停止倒计时
  if (intervalId) {
    clearInterval(intervalId)
    intervalId = null
  }
  timer.value = 0

  // 异步清除校验
  setTimeout(() => {
    if (resetFormRef.value) {
      resetFormRef.value.clearValidate()
    }
  }, 0)
}

const clearFieldError = (field) => {
  if (resetFormRef.value) resetFormRef.value.clearValidate(field)
}

// 规则校验
const checkPasswordRule = (val) => {
  if (!val || val.length < 8 || val.length > 16) return false
  let types = 0
  if (/[a-zA-Z]/.test(val)) types++
  if (/[0-9]/.test(val)) types++
  if (/[^a-zA-Z0-9]/.test(val)) types++
  return types >= 2
}

const validatePassword = (rule, val, cb) => {
  if (!val) cb(new Error('请输入新密码'))
  else if (!checkPasswordRule(val)) cb(new Error('密码需8-16位且含2种字符'))
  else cb()
}

const rules = computed(() => {
  const baseRules = {
    code: [{ required: true, message: '请输入验证码', trigger: 'blur' }],
    password: [{ validator: validatePassword, trigger: 'blur' }],
  }
  if (activeTab.value === 'email') {
    return {
      ...baseRules,
      target: [
        { required: true, message: '请输入邮箱', trigger: 'blur' },
        { type: 'email', message: '邮箱格式错误', trigger: 'blur' },
      ],
    }
  } else {
    return {
      ...baseRules,
      target: [
        { required: true, message: '请输入手机号', trigger: 'blur' },
        {
          pattern: /^1[3-9]\d{9}$/,
          message: '手机号格式错误',
          trigger: 'blur',
        },
      ],
    }
  }
})

const sendCode = async () => {
  if (!form.target) return resetFormRef.value.validateField('target')
  try {
    await resetFormRef.value.validateField('target')
    await sendCodeApi(form.target, 'reset')
    ElMessage.success('验证码已发送')
    timer.value = 60
    intervalId = setInterval(() => {
      timer.value--
      if (timer.value <= 0) {
        clearInterval(intervalId)
        intervalId = null
      }
    }, 1000)
  } catch (e) {}
}

const handleReset = async () => {
  if (!resetFormRef.value) return
  await resetFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        await resetPasswordApi(form)
        ElMessage.success('密码重置成功，请重新登录')
        router.push('/login')
      } catch (e) {
      } finally {
        loading.value = false
      }
    }
  })
}
</script>

<style scoped>
/* 样式复用 */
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
.code-flex {
  display: flex;
  width: 100%;
  align-items: center;
}
.code-btn {
  width: 110px;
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
  font-size: 14px;
}
.go-login {
  color: #667eea;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
}
.go-login:hover {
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
