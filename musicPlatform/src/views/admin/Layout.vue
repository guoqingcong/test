<template>
  <el-container class="admin-layout">
    <el-aside width="220px" class="aside-menu">
      <div class="logo-area">
        <img src="@/assets/images/logo.png" alt="logo" class="logo-img" />
        <span class="system-name">Melody Admin</span>
      </div>

      <el-menu
        active-text-color="#409EFF"
        background-color="#304156"
        text-color="#bfcbd9"
        :default-active="activeMenu"
        router
        class="el-menu-vertical"
      >
        <el-menu-item index="/admin/dashboard">
          <el-icon><Odometer /></el-icon>
          <span>工作台</span>
        </el-menu-item>
        <el-sub-menu index="operation">
          <template #title>
            <el-icon><DataBoard /></el-icon>
            <span>运营中心</span>
          </template>
          <el-menu-item index="/admin/operation">首页轮播图</el-menu-item>
          </el-sub-menu>

        <el-sub-menu index="content">
          <template #title>
            <el-icon><Headset /></el-icon>
            <span>内容管理</span>
          </template>
          <el-menu-item index="/admin/songs">歌曲审核</el-menu-item>
          <el-menu-item index="/admin/artists"> 歌手管理 </el-menu-item>
          <el-menu-item index="/admin/albums">专辑管理</el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="risk">
          <template #title>
            <el-icon><Warning /></el-icon>
            <span>风控中心</span>
          </template>
          <el-menu-item index="/admin/reports">举报处理</el-menu-item>
          <el-menu-item index="/admin/users">用户管理</el-menu-item>
        </el-sub-menu>

        <el-menu-item index="/admin/logs">
          <el-icon><Document /></el-icon>
          <span>操作日志</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="admin-header">
        <div class="header-left">
          <span class="welcome-text">欢迎回来，运营经理</span>
        </div>
        <div class="header-right">
          <el-dropdown>
            <span class="el-dropdown-link">
              <el-avatar :size="32" :src="adminInfo.avatar || defaultAvatar" />
              <span class="username">{{
                adminInfo.nickname || '加载中...'
              }}</span>
              <el-icon class="el-icon--right"><arrow-down /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="handleLogout"
                  >退出登录</el-dropdown-item
                >
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="admin-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  Headset,
  Odometer,
  User,
  Document,
  ArrowDown,
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getAdminInfo } from '@/api/modules/admin' // 引入API

const route = useRoute()
const router = useRouter()
const activeMenu = computed(() => route.path)
const defaultAvatar =
  'https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png'

// 定义响应式对象存储管理员信息
const adminInfo = ref({})

// 获取信息的函数
const fetchAdminInfo = async () => {
  try {
    const res = await getAdminInfo()
    adminInfo.value = res.data
  } catch (error) {
    console.error('获取用户信息失败', error)
    // 如果 Token 失效，可能需要踢出
    // router.push('/admin/login')
  }
}

const handleLogout = () => {
  localStorage.removeItem('admin_token')
  ElMessage.success('已安全退出')
  router.push('/admin/login')
}

// 挂载时调用
onMounted(() => {
  fetchAdminInfo()
})
</script>

<style scoped>
.admin-layout {
  height: 100vh;
  width: 100vw;
}

/* 侧边栏样式 */
.aside-menu {
  background-color: #304156;
  color: #fff;
  display: flex;
  flex-direction: column;
}

.logo-area {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  background-color: #2b3649;
  font-weight: bold;
  font-size: 18px;
  color: #fff;
}

.logo-img {
  width: 40px;
  height: 40px;
  object-fit: contain;
  border-radius: 8px;
  filter: drop-shadow(0 3px 8px rgba(0, 0, 0, 0.15));
  transition: all 0.3s cubic-bezier(0.23, 1, 0.32, 1);
}

.logo-area:hover .logo-img {
  transform: scale(1.08);
  filter: drop-shadow(0 4px 12px rgba(0, 0, 0, 0.25));
}

.el-menu-vertical {
  border-right: none;
}

/* 顶部 Header 样式 */
.admin-header {
  background-color: #fff;
  border-bottom: 1px solid #e6e6e6;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 20px;
  height: 60px;
}

.welcome-text {
  font-size: 14px;
  color: #666;
}

.header-right .el-dropdown-link {
  display: flex;
  align-items: center;
  cursor: pointer;
}
.username {
  margin-left: 8px;
  font-size: 14px;
  font-weight: 500;
  color: #333;
}

/* 主体区域背景 */
.admin-main {
  background-color: #f0f2f5;
  padding: 20px;
}
</style>
