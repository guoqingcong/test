import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useUserStore = defineStore('user', () => {
  // 初始化时尝试从 localStorage 读取
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || 'null'))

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

  return { token, userInfo, login, logout }
})