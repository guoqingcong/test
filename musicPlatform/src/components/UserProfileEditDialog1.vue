<template>
  <el-dialog 
    v-model="visible" 
    title="设置" 
    width="800px" 
    append-to-body
    class="user-settings-dialog"
  >
    <el-tabs v-model="activeTab" class="settings-tabs">
      <el-tab-pane label="基本设置" name="basic">
        <div class="edit-layout">
          <div class="form-section">
            <el-form label-position="top" :model="form">
              <el-form-item label="昵称" required>
                <el-input v-model="form.nickname" maxlength="20" show-word-limit />
              </el-form-item>
              <el-form-item label="性别">
                <el-radio-group v-model="form.gender">
                  <el-radio :label="1">男</el-radio>
                  <el-radio :label="2">女</el-radio>
                  <el-radio :label="0">保密</el-radio>
                </el-radio-group>
              </el-form-item>
              <el-form-item label="个人介绍">
                <el-input v-model="form.intro" type="textarea" :rows="4" />
              </el-form-item>
            </el-form>
            <el-button type="primary" :loading="loading" @click="submitBasic">保存基本信息</el-button>
          </div>

          <div class="avatar-section">
            <div class="section-label">头像设置</div>
            <div class="avatar-edit-wrapper" @click="openCropper">
              <img :src="form.avatar || defaultAvatar" class="current-avatar" />
              <div class="avatar-mask">
                <el-icon><Camera /></el-icon>
                <span>更换头像</span>
              </div>
            </div>
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="账号安全" name="security">
        <div class="security-container">
          <div class="security-item">
            <div class="item-info">
              <div class="item-title">手机绑定</div>
              <div class="item-desc">{{ form.phone || '未绑定手机' }}</div>
            </div>
            <el-button link type="primary" @click="handleBind('phone')">修改绑定</el-button>
          </div>

          <div class="security-item">
            <div class="item-info">
              <div class="item-title">邮箱绑定</div>
              <div class="item-desc">{{ form.email || '未绑定邮箱' }}</div>
            </div>
            <el-button link type="primary" @click="handleBind('email')">修改绑定</el-button>
          </div>

          <el-divider />

          <div class="password-section">
            <h3>修改密码</h3>
            <el-form :model="pwdForm" label-width="100px" style="margin-top: 20px;">
              <el-form-item label="原密码">
                <el-input v-model="pwdForm.oldPassword" type="password" show-password />
              </el-form-item>
              <el-form-item label="新密码">
                <el-input v-model="pwdForm.newPassword" type="password" show-password />
              </el-form-item>
              <el-form-item label="确认新密码">
                <el-input v-model="pwdForm.confirmPassword" type="password" show-password />
              </el-form-item>
              <el-form-item>
                <el-button type="danger" @click="submitPassword">同步修改密码</el-button>
              </el-form-item>
            </el-form>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>

    <AvatarCropperDialog ref="cropperRef" @success="onCropSuccess" />
  </el-dialog>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { updateUserInfo, updatePasswordApi, bindUserInfoApi } from '@/api/modules/client'
import { ElMessage } from 'element-plus'

const activeTab = ref('basic')
const visible = ref(false)
const loading = ref(false)
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

// 之前的基本资料逻辑保持不变...
const submitBasic = async () => {
  loading.value = true
  try {
    await updateUserInfo(form)
    ElMessage.success('资料保存成功')
  } finally { loading.value = false }
}

// 🔥 新增：提交密码修改
const submitPassword = async () => {
  if (pwdForm.newPassword !== pwdForm.confirmPassword) {
    return ElMessage.error('两次输入的新密码不一致')
  }
  try {
    await updatePasswordApi(pwdForm)
    ElMessage.success('密码修改成功，请重新登录')
    // 可选：跳转登录页
  } catch (e) { console.error(e) }
}

const open = (user) => {
  Object.assign(form, JSON.parse(JSON.stringify(user)))
  visible.value = true
}

defineExpose({ open })
</script>

<style scoped>
.settings-tabs { padding: 0 20px 20px; }
.edit-layout { display: flex; padding-top: 20px; }
.form-section { flex: 1; padding-right: 40px; border-right: 1px solid #eee; }
.avatar-section { width: 220px; padding-left: 40px; text-align: center; }

.security-container { padding: 20px; }
.security-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 15px 0;
  border-bottom: 1px solid #f5f5f5;
}
.item-title { font-weight: bold; font-size: 14px; margin-bottom: 5px; }
.item-desc { color: #999; font-size: 13px; }

.password-section h3 { font-size: 16px; color: #333; }
/* 复用之前的头像悬停样式... */
</style>