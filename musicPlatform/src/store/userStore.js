import { defineStore } from 'pinia'
import { ref,computed } from 'vue'

export const useUserStore = defineStore('user', () => {
  // 初始化时尝试从 localStorage 读取
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || 'null'))
  console.log("用户信息",userInfo.value);

  // 定义等级阶梯（与后端保持一致）
  const LEVEL_THRESHOLDS = [0, 10, 100, 300, 800, 2000, 5000, 10000, 20000, 50000, 100000]

  // 计算当前等级
  const currentLevel = computed(() => {
    const count = userInfo.value.listenCount || 0
    
    for (let i = LEVEL_THRESHOLDS.length - 1; i >= 0; i--) {
      if (count >= LEVEL_THRESHOLDS[i]) return i
    }
    return 0
  })

  // 定义设置用户信息的方法
  const setUserInfo = (data) => {
    // 采用合并对象的方式，防止丢失原有的其他字段
    userInfo.value = { ...userInfo.value, ...data }
    // 同步到本地存储，防止刷新页面丢失
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
  }

  // 登录动作
  const login = (newToken, newUserInfo) => {
    token.value = newToken
    userInfo.value = newUserInfo
    localStorage.setItem('token', newToken)
    localStorage.setItem('userInfo', JSON.stringify(newUserInfo))
  }

  // 退出动作
  const logout = () => {
    // token.value = ''
    // userInfo.value = null
    // localStorage.removeItem('token')
    // localStorage.removeItem('userInfo')
    // 1. 清理 LocalStorage
  localStorage.removeItem('token')
  localStorage.removeItem('userInfo')
  
  // 🔥 2. 清理播放器状态 (防止用户B听到用户A的歌)
  localStorage.removeItem('player_queue') 
  localStorage.removeItem('player_current')
  
  }

  return { token, userInfo, login, logout,setUserInfo,currentLevel }
})