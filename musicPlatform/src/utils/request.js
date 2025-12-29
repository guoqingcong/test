import axios from 'axios'
import { ElMessage } from 'element-plus'

// 创建 axios 实例
const service = axios.create({
  baseURL: '/api', // 这里匹配你 vue.config.js 或 vite.config.js 里的代理地址
  timeout: 60000   // 请求超时时间
})

// request 拦截器
service.interceptors.request.use(
  config => {
    // 尝试获取普通用户token
    let token = localStorage.getItem('token')
    
    // 如果是后台接口 (/admin 开头)，优先使用管理员 token
    if (config.url.includes('/admin')) {
       const adminToken = localStorage.getItem('admin_token')
       if (adminToken) token = adminToken
    }

    if (token) {
      config.headers['Authorization'] = `Bearer ${token}`
    }
    return config
  },
  error => {
    return Promise.reject(error)
  }
)
// response 拦截器
service.interceptors.response.use(
  response => {
    // 检查响应类型 
    // 如果是二进制数据 (blob) 或者流，直接返回，不走下面的 JSON 校验
    if (response.config.responseType === 'blob' || response.headers['content-type']?.includes('application/octet-stream') || response.headers['content-type']?.includes('application/vnd.ms-excel')) {
      return response.data
    }
    const res = response.data
    console.log(res);
    
    // 假设后端返回格式: { code: 200, message: 'ok', data: ... }
    if (res.code !== 200) {
      ElMessage.error(res.message || '系统错误')
      return Promise.reject(new Error(res.message || 'Error'))
    }
    return res
  },
  error => {
    if (error.response && error.response.status === 401) {
      const userStore = useUserStore()
      userStore.logout() // 清理本地 token 和 userInfo
      window.location.href = '/login'
    }
    return Promise.reject(error)
  }
)

export default service
