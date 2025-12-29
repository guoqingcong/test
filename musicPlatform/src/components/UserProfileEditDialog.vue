<template>
  <el-dialog 
    v-model="visible" 
    title="个人设置" 
    width="850px" 
    :close-on-click-modal="false"
    append-to-body
    class="modern-settings-dialog"
  >
    <div class="settings-container">
      <el-tabs v-model="activeTab" tab-position="left" class="custom-side-tabs">
        <el-tab-pane label="基本资料" name="basic">
          <div class="pane-content">
            <h3 class="pane-title">基本信息</h3>
            <div class="edit-layout">
              <div class="form-section">
                <el-form label-position="top" :model="form" class="modern-form">
                  <el-form-item label="昵称" required>
                    <el-input v-model="form.nickname" maxlength="20" show-word-limit placeholder="起一个响亮的昵称" />
                  </el-form-item>
                  
                  <el-form-item label="性别">
                    <el-radio-group v-model="form.gender" class="modern-radio">
                      <el-radio-button :label="1">男</el-radio-button>
                      <el-radio-button :label="0">女</el-radio-button>
                      <el-radio-button :label="2">保密</el-radio-button>
                    </el-radio-group>
                  </el-form-item>
                  
                  <el-form-item label="所在地区">
                    <el-input v-model="form.location" placeholder="例如：上海 - 浦东新区" :prefix-icon="Location" />
                  </el-form-item>
                  
                  <el-form-item label="个人介绍">
                    <el-input 
                      v-model="form.intro" 
                      type="textarea" 
                      :rows="4" 
                      maxlength="300" 
                      show-word-limit 
                      placeholder="用一句话介绍一下自己..."
                      resize="none"
                    />
                  </el-form-item>

                  <div class="form-footer">
                    <el-button type="primary" :loading="loading" @click="submitBasic" class="save-btn">
                      保存更改
                    </el-button>
                  </div>
                </el-form>
              </div>

              <div class="avatar-section">
                <div class="avatar-upload-card">
                  <div class="avatar-wrapper" @click="handleEditAvatar">
                    <img :src="form.avatar || defaultAvatar" class="img-content" />
                    <div class="hover-mask">
                      <el-icon><Camera /></el-icon>
                      <span>更换头像</span>
                    </div>
                  </div>
                  <p class="upload-tip">支持 JPG/PNG<br>小于 2MB</p>
                </div>
              </div>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="账号安全" name="security">
          <div class="pane-content">
            <h3 class="pane-title">安全设置</h3>
            <div class="security-list">
              <div class="security-card" :class="{ 'is-active': showBindPhone }">
                <div class="card-header">
                  <div class="info">
                    <el-icon class="lead-icon"><Iphone /></el-icon>
                    <div class="text">
                      <span class="label">手机绑定</span>
                      <span class="status" :class="{ 'bound': form.phone }">
                        {{ form.phone ? `已绑定：${form.phone}` : '未绑定' }}
                      </span>
                    </div>
                  </div>
                  <el-button link type="primary" @click="showBindPhone = !showBindPhone">
                    {{ showBindPhone ? '取消' : '修改' }}
                  </el-button>
                </div>
                
                <el-collapse-transition>
                  <div v-if="showBindPhone" class="bind-expand-form">
                    <div class="form-row">
                      <el-input v-model="bindData.phone" placeholder="输入新手机号">
                        <template #append>
                          <el-button @click="sendBindCode('phone')" :disabled="countdown > 0" class="code-btn">
                            {{ countdown > 0 ? `${countdown}s` : '获取验证码' }}
                          </el-button>
                        </template>
                      </el-input>
                    </div>
                    <div class="form-row">
                      <el-input v-model="bindData.code" placeholder="输入验证码" />
                      <el-button type="primary" @click="doBind('phone')">确定绑定</el-button>
                    </div>
                  </div>
                </el-collapse-transition>
              </div>

              <div class="security-card" :class="{ 'is-active': showBindEmail }">
                <div class="card-header">
                  <div class="info">
                    <el-icon class="lead-icon"><Message /></el-icon>
                    <div class="text">
                      <span class="label">邮箱绑定</span>
                      <span class="status" :class="{ 'bound': form.email }">
                        {{ form.email ? `已绑定：${form.email}` : '未绑定邮箱' }}
                      </span>
                    </div>
                  </div>
                  <el-button link type="primary" @click="showBindEmail = !showBindEmail">
                    {{ showBindEmail ? '取消' : '修改' }}
                  </el-button>
                </div>

                <el-collapse-transition>
                  <div v-if="showBindEmail" class="bind-expand-form">
                    <div class="form-row">
                      <el-input v-model="bindData.email" placeholder="输入新邮箱地址">
                        <template #append>
                          <el-button @click="sendBindCode('email')" :disabled="countdown > 0" class="code-btn">
                            {{ countdown > 0 ? `${countdown}s` : '获取验证码' }}
                          </el-button>
                        </template>
                      </el-input>
                    </div>
                    <div class="form-row">
                      <el-input v-model="bindData.code" placeholder="输入验证码" />
                      <el-button type="primary" @click="doBind('email')">确定绑定</el-button>
                    </div>
                  </div>
                </el-collapse-transition>
              </div>

              <div class="password-card">
                <h4 class="sub-title">修改登录密码</h4>
                <el-form :model="pwdForm" label-width="90px" class="pwd-form">
                  <el-form-item label="原密码">
                    <el-input v-model="pwdForm.oldPassword" type="password" show-password placeholder="请输入当前密码" />
                  </el-form-item>
                  <div class="new-pwd-group">
                    <el-form-item label="新密码">
                      <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="6-20位字符" />
                    </el-form-item>
                    <el-form-item label="确认新密码">
                      <el-input v-model="pwdForm.confirmPassword" type="password" show-password placeholder="再次输入新密码" />
                    </el-form-item>
                  </div>
                  <el-form-item>
                    <el-button type="danger" @click="submitPassword" class="pwd-submit">
                      更新账号密码
                    </el-button>
                  </el-form-item>
                </el-form>
              </div>
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <AvatarCropperDialog ref="avatarCropperRef" @success="onCropSuccess" />
  </el-dialog>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { Camera, Location, Iphone, Message } from '@element-plus/icons-vue'
import { updateUserInfo, updatePasswordApi, bindUserInfoApi, sendCodeApi } from '@/api/modules/client'
import { useUserStore } from '@/store/userStore'
import AvatarCropperDialog from './AvatarCropperDialog.vue'

const emit = defineEmits(['refresh'])
const userStore = useUserStore()

const visible = ref(false)
const activeTab = ref('basic')
const loading = ref(false)
const avatarCropperRef = ref(null)
const defaultAvatar = '/default-avatar.png'
const countdown = ref(0)
const showBindPhone = ref(false)
const showBindEmail = ref(false)

const form = reactive({
  id: null, nickname: '', gender: 0, intro: '', avatar: '', location: '', phone: '', email: ''
})

const pwdForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })
const bindData = reactive({ phone: '', email: '', code: '' })

const open = (user) => {
  if (!user) return
  Object.assign(form, JSON.parse(JSON.stringify(user)))
  visible.value = true
}

const handleEditAvatar = () => avatarCropperRef.value.open(null, form.id)
const onCropSuccess = (url) => form.avatar = url

const submitBasic = async () => {
  if (!form.nickname.trim()) return ElMessage.warning('昵称不能为空')
  loading.value = true
  try {
    const res = await updateUserInfo(form)
    if (res.code === 200) {
      userStore.setUserInfo({...form})
      ElMessage.success('个人资料已更新')
      emit('refresh')
    }
  } catch (e) { console.error(e) } finally { loading.value = false }
}

const submitPassword = async () => {
  if (pwdForm.newPassword !== pwdForm.confirmPassword) return ElMessage.error('两次密码不一致')
  try {
    await updatePasswordApi(pwdForm)
    ElMessage.success('密码修改成功')
    visible.value = false
  } catch (e) { console.error(e) }
}

const sendBindCode = async (type) => {
  const target = type === 'phone' ? bindData.phone : bindData.email
  if (!target) return ElMessage.warning(`请输入${type === 'phone' ? '手机' : '邮箱'}`)
  try {
    await sendCodeApi(target, 'bind')
    ElMessage.success('验证码已发送')
    countdown.value = 60
    const timer = setInterval(() => {
      countdown.value--
      if (countdown.value <= 0) clearInterval(timer)
    }, 1000)
  } catch (e) { ElMessage.error(e.message) }
}

const doBind = async (type) => {
  if (!bindData.code) return ElMessage.warning('请输入验证码')
  const target = type === 'phone' ? bindData.phone : bindData.email
  try {
    await bindUserInfoApi({ target, type, code: bindData.code })
    type === 'phone' ? (form.phone = target, showBindPhone.value = false) : (form.email = target, showBindEmail.value = false)
    bindData.code = ''
    ElMessage.success('绑定成功')
    emit('refresh')
  } catch (e) { ElMessage.error(e.message) }
}

defineExpose({ open })
</script>

<style scoped lang="scss">
$primary-color: #c20c0c;
$bg-light: #f9f9f9;
$border-color: #ebeef5;

.modern-settings-dialog {
  :deep(.el-dialog__body) { padding: 0 !important; }
  :deep(.el-dialog__header) { margin-right: 0; padding: 20px 25px; border-bottom: 1px solid $border-color; }
}

.settings-container {
  height: 580px;
  background: #fff;
}

/* 侧边导航美化 */
.custom-side-tabs {
  height: 100%;
  :deep(.el-tabs__header) {
    margin-right: 0;
    background: #fcfcfc;
    border-right: 1px solid $border-color;
    width: 160px;
  }
  :deep(.el-tabs__item) {
    height: 55px;
    text-align: center;
    font-size: 15px;
    &.is-active {
      background: #fff;
      color: $primary-color;
      font-weight: bold;
    }
  }
  :deep(.el-tabs__active-bar) { background-color: $primary-color; width: 3px; }
  :deep(.el-tabs__nav-wrap::after) { display: none; }
}

.pane-content {
  padding: 0px 40px;
  height: 580px;
  overflow-y: auto;
}

.pane-title {
  font-size: 18px;
  margin-bottom: 25px;
  color: #333;
  font-weight: 600;
  display: flex;
  align-items: center;
  &:before {
    content: '';
    width: 4px;
    height: 18px;
    background: $primary-color;
    margin-right: 12px;
    border-radius: 2px;
  }
}

.edit-layout {
  display: flex;
  gap: 50px;
}

.form-section { flex: 1; }

/* 输入框样式重写 */
.modern-form {
  :deep(.el-form-item__label) {
    padding-bottom: 8px;
    font-weight: 500;
    color: #666;
  }
  :deep(.el-input__wrapper) {
    background-color: $bg-light;
    box-shadow: none !important;
    border: 1px solid transparent;
    transition: all 0.3s;
    &:hover, &.is-focus {
      border-color: #ddd;
      background-color: #fff;
    }
  }
}

.modern-radio {
  :deep(.el-radio-button__inner) {
    border-radius: 4px;
    margin-right: 10px;
    border: 1px solid #dcdfe6 !important;
    box-shadow: none !important;
  }
  :deep(.el-radio-button:first-child .el-radio-button__inner) { border-radius: 4px; }
  :deep(.el-radio-button__original-radio:checked + .el-radio-button__inner) {
    background-color: $primary-color;
    border-color: $primary-color !important;
  }
}

.avatar-upload-card {
  width: 180px;
  display: flex;
  flex-direction: column;
  align-items: center;
  
  .avatar-wrapper {
    width: 140px;
    height: 140px;
    border-radius: 50%;
    overflow: hidden;
    position: relative;
    cursor: pointer;
    border: 4px solid #fff;
    box-shadow: 0 4px 15px rgba(0,0,0,0.1);
    
    .img-content { width: 100%; height: 100%; object-fit: cover; transition: transform 0.5s; }
    
    .hover-mask {
      position: absolute;
      inset: 0;
      background: rgba(0,0,0,0.5);
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      color: #fff;
      opacity: 0;
      transition: opacity 0.3s;
      el-icon { font-size: 24px; margin-bottom: 4px; }
      span { font-size: 12px; }
    }
    
    &:hover {
      .img-content { transform: scale(1.1); }
      .hover-mask { opacity: 1; }
    }
  }
  
  .upload-tip {
    margin-top: 15px;
    font-size: 12px;
    color: #999;
    text-align: center;
    line-height: 1.6;
  }
}

.save-btn {
  width: 120px;
  height: 40px;
  border-radius: 20px;
  background: $primary-color;
  border: none;
  font-size: 15px;
  margin-top: 10px;
}

/* 账号安全卡片样式 */
.security-card {
  background: $bg-light;
  border-radius: 12px;
  padding: 20px;
  margin-bottom: 15px;
  border: 1px solid transparent;
  transition: all 0.3s;
  
  &.is-active {
    background: #fff;
    border-color: $border-color;
    box-shadow: 0 5px 15px rgba(0,0,0,0.05);
  }

  .card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    
    .info {
      display: flex;
      align-items: center;
      gap: 15px;
      .lead-icon { font-size: 24px; color: #444; }
      .text {
        display: flex;
        flex-direction: column;
        .label { font-size: 14px; font-weight: bold; color: #333; }
        .status { 
          font-size: 12px; color: #999; 
          &.bound { color: #67C23A; }
        }
      }
    }
  }
}

.bind-expand-form {
  margin-top: 20px;
  padding-top: 20px;
  border-top: 1px dashed #ddd;
  .form-row {
    display: flex;
    gap: 10px;
    margin-bottom: 12px;
    &:last-child { margin-bottom: 0; }
  }
  .code-btn { color: $primary-color; font-weight: 500; }
}

.password-card {
  margin-top: 40px;
  padding: 25px;
  background: #fff;
  border: 1px solid $border-color;
  border-radius: 12px;
  
  .sub-title { font-size: 15px; margin-bottom: 20px; color: #333; }
  .pwd-submit { border-radius: 20px; padding: 0 25px; }
}

.new-pwd-group {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}
</style>