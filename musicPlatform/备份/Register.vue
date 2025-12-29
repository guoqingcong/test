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
        
        <el-tabs v-model="activeTab" class="custom-tabs" @tab-click="handleTabClick">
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
          <el-form-item prop="email" v-if="activeTab === 'email'">
            <el-input 
              v-model="form.email" 
              placeholder="请输入您的邮箱地址"
              :prefix-icon="Message"
              @focus="clearFieldError('email')"
            />
          </el-form-item>

          <el-form-item prop="phone" v-if="activeTab === 'phone'">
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
                style="flex: 1; margin-right: 12px;"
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

          <el-form-item prop="password">
            <el-input 
              v-model="form.password" 
              type="password" 
              placeholder="设置密码"
              show-password
              :prefix-icon="Lock"
              @input="checkStrength"
              @focus="clearFieldError('password')"
            />
            <div class="strength-wrapper" v-show="form.password">
               <div class="strength-bar">
                 <div class="fill" :style="{ width: strengthWidth, background: strengthColor }"></div>
               </div>
               <span class="strength-text" :style="{ color: strengthColor }">
                 {{ strengthText }}
               </span>
            </div>
          </el-form-item>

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

          <el-form-item prop="agreement">
            <el-checkbox v-model="form.agreement" @change="clearFieldError('agreement')">
              我已阅读并同意 <span class="link-text">《用户协议》</span> 与 <span class="link-text">《隐私政策》</span>
            </el-checkbox>
          </el-form-item>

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
import { ref, reactive, computed, nextTick } from 'vue'
import { Message, Key, Lock, Headset, Iphone, CircleCheck } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'

const router = useRouter()
const registerFormRef = ref(null)
const loading = ref(false)
const timer = ref(0)
const activeTab = ref('email')

const form = reactive({
  email: '',
  phone: '',
  code: '',
  password: '',
  confirmPassword: '',
  agreement: false
})

// 确认密码逻辑
const validateConfirmPass = (rule, value, callback) => {
  if (value === '') {
    callback(new Error('请再次输入密码'))
  } else if (value !== form.password) {
    callback(new Error('两次密码不一致'))
  } else {
    callback()
  }
}

// 表单规则
const rules = computed(() => {
  const baseRules = {
    code: [{ required: true, message: '请输入验证码', trigger: 'blur' }],
    // 优化点：移除了 explicit 的 { min: 8 } 规则，避免红色报错占高
    // 只保留正则校验，提示语精简
    password: [
      { required: true, message: '请输入密码', trigger: 'blur' },
      // 这个正则校验用于拦截提交，但我们通过下方的 UI 提示来引导用户，避免红色文字一直跳
      { pattern: /^(?=.*[A-Za-z])(?=.*\d)[A-Za-z\d]{8,}$/, message: '需含字母数字', trigger: 'blur' }
    ],
    confirmPassword: [{ validator: validateConfirmPass, trigger: 'blur' }],
    agreement: [{ validator: (rule, val, cb) => val ? cb() : cb(new Error('请勾选协议')), trigger: 'change' }]
  }

  if (activeTab.value === 'email') {
    return { ...baseRules, email: [{ required: true, message: '请输入邮箱', trigger: 'blur' }, { type: 'email', message: '格式有误', trigger: 'blur' }] }
  } else {
    return { ...baseRules, phone: [{ required: true, message: '请输入手机号', trigger: 'blur' }, { pattern: /^1[3-9]\d{9}$/, message: '格式有误', trigger: 'blur' }] }
  }
})

// 核心修复：切换 Tab 时，彻底清除校验报错，避免出现红色提示
const handleTabClick = () => {
  // 1. 清空输入值
  form.email = ''
  form.phone = ''
  form.code = ''
  // 2. 等待 DOM 更新后清除校验状态
  nextTick(() => {
    if (registerFormRef.value) {
      registerFormRef.value.clearValidate()
    }
  })
}

// 体验优化：获取焦点时移除该字段报错
const clearFieldError = (field) => {
  if (registerFormRef.value) {
    registerFormRef.value.clearValidate(field)
  }
}

// 发送验证码
const sendCode = () => {
  const targetField = activeTab.value === 'email' ? 'email' : 'phone'
  registerFormRef.value.validateField(targetField, (isValid) => {
    if (isValid) {
      ElMessage.success(`验证码已发送`)
      timer.value = 60
      const interval = setInterval(() => {
        timer.value--
        if (timer.value <= 0) clearInterval(interval)
      }, 1000)
    }
  })
}

// 密码强度逻辑（已包含长度判断）
const strengthLevel = ref(0)
const checkStrength = (val) => {
  let lv = 0
  if (!val) { strengthLevel.value = 0; return }
  
  // 只有长度足够才开始计算强度，否则算0级
  if (val.length >= 8) {
    lv = 1 // 基础分
    if (/[A-Z]/.test(val)) lv++ 
    if (/[0-9]/.test(val)) lv++ 
    if (/[^A-Za-z0-9]/.test(val)) lv++ 
  }
  
  strengthLevel.value = Math.min(lv, 3)
  
  // 联动校验确认密码
  if (form.confirmPassword) {
    registerFormRef.value.validateField('confirmPassword')
  }
}

// 动态计算宽度和颜色
const strengthWidth = computed(() => {
  // 如果长度不够8位，进度条给一点点(10%)作为提示，否则按等级给
  if (form.password.length > 0 && form.password.length < 8) return '10%' 
  return ['0%', '33%', '66%', '100%'][strengthLevel.value]
})

const strengthColor = computed(() => {
  if (form.password.length > 0 && form.password.length < 8) return '#909399' // 灰色提示
  return ['#ddd', '#F56C6C', '#E6A23C', '#67C23A'][strengthLevel.value]
})

// 核心优化：如果长度不够，文字直接显示“至少8位”，节省空间
const strengthText = computed(() => {
  if (!form.password) return ''
  if (form.password.length < 8) return '至少8位'
  return ['', '弱', '中', '强'][strengthLevel.value]
})

const handleRegister = async () => {
  if (!registerFormRef.value) return
  await registerFormRef.value.validate((valid) => {
    if (valid) {
      loading.value = true
      setTimeout(() => {
        loading.value = false
        ElMessage.success('注册成功')
        router.push('/login')
      }, 1500)
    }
  })
}
</script>

<style scoped>
/* ------ 布局容器 ------ */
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
.bg-overlay { position: absolute; top: 0; left: 0; width: 100%; height: 100%; opacity: 0.1; background: url('@/assets/bg-music.png') center/cover; }
.content-layer { position: relative; z-index: 10; text-align: center; }
.brand-box { display: flex; align-items: center; justify-content: center; margin-bottom: 20px; font-size: 24px; font-weight: bold; }
.brand-icon { margin-right: 10px; font-size: 32px; }
.main-title { font-size: 52px; margin: 0 0 15px 0; letter-spacing: 2px; }
.sub-title { font-size: 18px; opacity: 0.85; }

.circle { position: absolute; border-radius: 50%; background: rgba(255,255,255,0.1); backdrop-filter: blur(8px); }
.c1 { width: 300px; height: 300px; top: -60px; left: -60px; }
.c2 { width: 180px; height: 180px; bottom: 40px; right: 40px; }

/* ------ 右侧表单区 ------ */
.right-panel {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
}

.form-box { width: 80%; max-width: 400px; }
.form-title { font-size: 28px; color: #333; margin-bottom: 20px; font-weight: 600; }

/* Tabs */
.custom-tabs { margin-bottom: 15px; }
:deep(.el-tabs__nav-wrap::after) { height: 1px; background: #eee; }
:deep(.el-tabs__active-bar) { background: #667eea; }
:deep(.el-tabs__item.is-active) { color: #667eea; }

/* 验证码 */
.code-flex { display: flex; width: 100%; align-items: center; }
.code-btn { width: 110px; }

/* 密码强度条优化：极简风格 */
.strength-wrapper {
  display: flex;
  align-items: center;
  margin-top: 8px;
  width: 100%; /* 占满宽度 */
}
.strength-bar {
  flex: 1; /* 占据剩余空间 */
  height: 4px;
  background: #f2f2f2;
  border-radius: 2px;
  margin-right: 12px; /* 与文字的间距 */
  overflow: hidden;
}
.strength-bar .fill { height: 100%; transition: all 0.3s; }

/* 强度文字：固定宽度，防止抖动，靠右对齐 */
.strength-text {
  font-size: 12px;
  white-space: nowrap; /* 不换行 */
  min-width: 50px; /* 预留空间 */
  text-align: right;
  transition: color 0.3s;
  font-weight: 500;
}

/* 底部与按钮 */
.link-text { color: #667eea; cursor: pointer; }
.footer-link { margin-top: 20px; text-align: center; font-size: 14px; color: #666; }
.go-login { color: #667eea; text-decoration: none; font-weight: bold; margin-left: 5px; }
.submit-btn {
  width: 100%;
  height: 46px;
  font-size: 16px;
  background: linear-gradient(90deg, #667eea 0%, #764ba2 100%);
  border: none;
  margin-top: 10px;
}
.submit-btn:hover { opacity: 0.9; transform: translateY(-1px); }

/* 响应式 */
@media (max-width: 768px) {
  .left-panel { display: none; }
  .form-box { width: 90%; }
}
</style>