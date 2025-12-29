<template>
  <div class="init-container">
    <el-card class="box-card">
      <template #header>
        <div class="card-header">
          <span>🛠️ 管理员账号初始化工具</span>
          <el-tag type="danger" size="small">仅限测试环境</el-tag>
        </div>
      </template>
      
      <el-form 
        :model="form" 
        :rules="rules" 
        ref="formRef" 
        label-width="100px"
        size="large"
      >
        <el-form-item label="开发密钥" prop="devSecret">
          <el-input 
            v-model="form.devSecret" 
            placeholder="请输入后端约定的密钥" 
            type="password"
            show-password
          />
        </el-form-item>

        <el-divider />

        <el-form-item label="登录账号" prop="username">
          <el-input v-model="form.username" placeholder="如: admin" />
        </el-form-item>

        <el-form-item label="登录密码" prop="password">
          <el-input v-model="form.password" placeholder="设置密码" show-password />
        </el-form-item>

        <el-form-item label="管理昵称" prop="nickname">
          <el-input v-model="form.nickname" placeholder="如: 陈建国" />
        </el-form-item>
        
        <el-form-item label="联系手机" prop="phone">
          <el-input v-model="form.phone" placeholder="选填" />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleSubmit" :loading="loading" style="width: 100%">
            立即创建
          </el-button>
        </el-form-item>
        
        <div style="text-align: center; margin-top: 10px;">
          <router-link to="/admin/login" style="color: #409EFF; font-size: 14px; text-decoration: none;">去登录后台</router-link>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import axios from '@/utils/request' // 假设已封装

const formRef = ref(null)
const loading = ref(false)

const form = reactive({
  devSecret: '', // 对应后端的 dev666
  username: '',
  password: '',
  nickname: '',
  phone: ''
})

const rules = {
  devSecret: [{ required: true, message: '必须输入开发密钥', trigger: 'blur' }],
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }]
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        // 调用刚刚写的后端接口
        await axios.post('/admin/auth/create-test', form)
        
        ElMessage.success(`管理员 ${form.nickname} 创建成功！`)
        // 清空表单
        form.username = ''
        form.password = ''
        form.nickname = ''
        form.phone = ''
      } catch (e) {
        // 错误由拦截器处理
      } finally {
        loading.value = false
      }
    }
  })
}
</script>

<style scoped>
.init-container {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  background-color: #f0f2f5;
}
.box-card {
  width: 500px;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: bold;
}
</style>