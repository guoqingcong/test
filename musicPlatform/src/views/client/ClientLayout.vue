<template>
  <div class="client-layout">
    <header class="nav-header">
      <div class="header-content">
        <div class="logo-area" @click="$router.push('/')">
          <div class="logo-icon"><Headset /></div>
          <span class="logo-text">Melody Music</span>
        </div>

        <div class="nav-links">
          <router-link to="/home" active-class="active">发现音乐</router-link>
          <router-link to="/my" active-class="active">我的音乐</router-link>
          <router-link to="/toplist" class="nav-item" active-class="active">排行榜</router-link>
        </div>

        <div class="right-area">
          <SearchBox />

          <div class="user-area">
            <template v-if="userStore.userInfo">
              <el-dropdown trigger="hover">
                <div class="avatar-wrapper">
                  <el-avatar
                    :size="32"
                    :src="userStore.userInfo.avatar || defaultAvatar"
                  />
                  <span class="username">{{
                    userStore.userInfo.nickname
                  }}</span>
                  <el-icon><CaretBottom /></el-icon>
                </div>
                <template #dropdown>
                  <el-dropdown-menu class="user-dropdown">
                    <el-dropdown-item @click="goToMyHome">
  <el-icon><User /></el-icon>我的主页
</el-dropdown-item>
                    <el-dropdown-item @click="$router.push(`/user/message/${userStore.userInfo.id}`)"
                      ><el-icon><Message /></el-icon>我的消息</el-dropdown-item
                    >
                    <el-dropdown-item @click="router.push(`/user/level/${userStore.userInfo.id}`)">
        <el-icon><Medal /></el-icon>我的等级
        <span class="level-tag-nav">Lv.{{ userStore.currentLevel }}</span>
      </el-dropdown-item>
                    <el-dropdown-item
                      ><el-icon><Trophy /></el-icon>VIP会员</el-dropdown-item
                    >
                    <el-dropdown-item divided @click="$router.push('/setting')"
                      ><el-icon><Setting /></el-icon>个人设置</el-dropdown-item
                    >
                    <el-dropdown-item @click="$router.push('/auth/verify')"
                      ><el-icon><Postcard /></el-icon>实名认证</el-dropdown-item
                    >
                    <el-dropdown-item divided @click="logout"
                      ><el-icon><SwitchButton /></el-icon
                      >退出登录</el-dropdown-item
                    >
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </template>
            <template v-else>
              <span class="login-btn" @click="$router.push('/login')"
                >登录</span
              >
            </template>
          </div>
        </div>
      </div>
    </header>

    <main class="main-content">
      <router-view />
    </main>

    <BottomPlayer />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useUserStore } from '@/store/userStore'
import { useRouter } from 'vue-router'
import {
  Headset,
  Search,
  CaretBottom,
  User,
  Message,
  Medal,
  Trophy,
  Setting,
  Postcard,
  SwitchButton,
} from '@element-plus/icons-vue'
import BottomPlayer from '@/components/BottomPlayer.vue'
import SearchBox from '@/components/SearchBox.vue'
import { ElMessage } from 'element-plus'
import { storeToRefs } from 'pinia'

const router = useRouter()
const keyword = ref('')
const userStore = useUserStore()
const defaultAvatar =
  'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'
  // 使用 storeToRefs 可以确保 userInfo 是响应式的，且不会因为解构丢失响应性
const { userInfo } = storeToRefs(userStore)

// // 搜索功能
// const handleSearch = () => {
//   if (keyword.value.trim()) {
//     // 跳转到搜索结果页 (需要你自己实现 SearchResult.vue)
//     router.push({ path: '/search', query: { q: keyword.value } })
//   } else {
//     ElMessage.warning('请输入搜索内容')
//   }
// }

const goToMyHome = () => {
  if (userInfo.value && userInfo.value.id) {
    router.push(`/user/home/${userInfo.value.id}`)
  } else {
    console.error('用户信息未加载或未登录')
    // 可选：跳转到登录页
    router.push('/login')
  }
}

const logout = () => {
  // 1. 立即清理本地持久化数据（如 localStorage 中的 Token）
  userStore.logout()

  // 2. 使用 replace 而不是 push，避免返回历史记录
  router.replace('/login').then(() => {
    // 3. 强制刷新页面！
    // 这一步能确保所有 Vue 组件、Pinia Store 状态被物理清空，解决“转圈”或“延迟”问题
    location.reload()
  })

  ElMessage.success('已退出登录')
}

onMounted(() => {
  const token = localStorage.getItem('token')
  if (!token) return

  // 如果有 token，尝试从 localStorage 恢复用户信息
  const cachedUser = localStorage.getItem('userInfo')
  if (cachedUser) {
    try {
      const userInfo = JSON.parse(cachedUser)
      // 直接赋值到 store 的 userInfo
      userStore.userInfo = userInfo
    } catch (e) {
      console.error('用户信息解析失败:', e)
    }
  }
})
</script>

<style scoped>
.nav-header {
  height: 70px;
  background: #242424;
  color: #ccc; /* 仿网易云深色顶栏 */
  position: sticky;
  top: 0;
  z-index: 1000;
  border-bottom: 1px solid #000;
}
.header-content {
  max-width: 1200px;
  margin: 0 auto;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.logo-area {
  display: flex;
  align-items: center;
  cursor: pointer;
  color: #fff;
  font-size: 22px;
  font-weight: bold;
  gap: 8px;
}
.logo-icon {
  background: #c20c0c;
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.nav-links {
  display: flex;
  gap: 30px;
  height: 100%;
}
.nav-links a {
  display: flex;
  align-items: center;
  padding: 0 15px;
  color: #ccc;
  text-decoration: none;
  height: 100%;
  position: relative;
}
.nav-links a:hover,
.nav-links a.active {
  background: #000;
  color: #fff;
}
.nav-links a.active::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 50%;
  transform: translateX(-50%);
  width: 0;
  height: 0;
  border-left: 6px solid transparent;
  border-right: 6px solid transparent;
  border-bottom: 6px solid #c20c0c;
}

.right-area {
  display: flex;
  align-items: center;
  gap: 20px;
}
.search-input {
  width: 200px;
  :deep(.el-input__wrapper) {
    border-radius: 20px;
    background: #fff;
  }
}

.user-area {
  cursor: pointer;
}
.avatar-wrapper {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #ccc;
}
.avatar-wrapper:hover {
  color: #fff;
}
.login-btn {
  color: #787878;
  font-size: 14px;
}
.login-btn:hover {
  color: #ccc;
  text-decoration: underline;
}

.level-tag {
  font-size: 12px;
  font-style: italic;
  color: #c20c0c;
  font-weight: bold;
  border: 1px solid #c20c0c;
  padding: 0 2px;
  border-radius: 2px;
  margin-left: 5px;
  transform: scale(0.9);
}
</style>
