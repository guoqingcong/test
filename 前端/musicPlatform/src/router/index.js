import { createRouter, createWebHistory } from 'vue-router'
import { getAdminInfo } from '@/api/modules/admin'
import { ElMessage } from 'element-plus'

const routes = [
  {
    path: '/',
    redirect: '/home',
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/auth/Login.vue'),
    meta: { title: '登录 - Melody Music' },
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('../views/auth/Register.vue'),
    meta: { title: '注册 - Melody Music' },
  },
  {
    path: '/forgot-password',
    name: 'ForgotPassword',
    component: () => import('../views/auth/ForgotPassword.vue'),
    meta: { title: '找回密码' },
  },
  // 管理员登录页面
  {
    path: '/admin/login',
    name: 'AdminLogin',
    component: () => import('../views/admin/AdminLogin.vue'),
    meta: { title: '后台登录' },
  },
  // 管理员初始化页面
  {
    path: '/admin/init',
    name: 'AdminInit',
    component: () => import('../views/admin/AdminInit.vue'),
    meta: { title: '初始化管理员' },
  },
  // 管理员主体布局 (需要认证)
  {
    path: '/admin',
    component: () => import('../views/admin/Layout.vue'),
    redirect: '/admin/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'AdminDashboard',
        component: () => import('../views/admin/Dashboard.vue'),
        meta: { title: '工作台' },
      },
      {
        path: 'operation',
        name: 'OperationManage',
        component: () => import('../views/admin/OperationManage.vue'),
        meta: { title: '运营管理' },
      },
      {
        path: 'reports',
        name: 'ReportManage',
        component: () => import('../views/admin/ReportManage.vue'),
        meta: { title: '举报处理' },
      },
      {
        path: 'songs',
        name: 'SongManage',
        component: () => import('../views/admin/SongManage.vue'),
        meta: { title: '歌曲管理' },
      },
      {
        path: 'artists',
        name: 'ArtistManage',
        component: () => import('../views/admin/ArtistManage.vue'),
        meta: { title: '歌手管理' },
      },
      {
        path: 'albums',
        name: 'AlbumManage',
        component: () => import('../views/admin/AlbumManage.vue'),
      },
      {
        path: 'users',
        name: 'UserManage',
        component: () => import('../views/admin/UserManage.vue'),
        meta: { title: '用户管理' },
      },
      {
        path: 'logs',
        name: 'LogManage',
        component: () => import('../views/admin/LogManage.vue'),
        meta: { title: '操作日志' },
      },
    ],
  },
  {
    path: '/',
    component: () => import('../views/client/ClientLayout.vue'),
    redirect: '/home',
    children: [
      { path: 'home', component: () => import('../views/client/Home.vue') },
      {
        path: 'my',
        component: () => import('../views/client/MyMusic.vue'),
        meta: { title: '我的音乐' },
      },
      {
        path: 'song/:id',
        component: () => import('../views/client/SongDetail.vue'),
        meta: { title: '歌曲详情' },
      },
      {
        path: '/artist/:id',
        name: 'ArtistDetail',
        component: () => import('@/views/client/ArtistDetail.vue'), // 确保路径正确
        meta: { title: '歌手详情' },
      },
      {
        path: '/album/:id',
        name: 'AlbumDetail',
        component: () => import('@/views/client/AlbumDetail.vue'), // 确保路径准确
      },
      { path: 'search', component: () => import('../views/client/Search.vue') },
      {
        path: 'playlist/:id',
        component: () => import('../views/client/PlaylistDetail.vue'),
      },
      // 在 client children 下添加
      {
        path: 'playlist',
        component: () => import('../views/client/PlaylistSquare.vue'),
        meta: { title: '歌单广场' },
      },
      {
        path: 'discovery', // 或者 'songs'
        component: () => import('../views/client/NewSongList.vue'),
        meta: { title: '新歌速递' },
      },
      {
        path: 'toplist',
        name: 'TopList',
        component: () => import('../views/client/TopList.vue'),
        meta: { title: '排行榜' },
      },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach(async (to, from, next) => {
  const adminToken = localStorage.getItem('admin_token')

  // 1. 判断是否访问后台
  if (to.path.startsWith('/admin')) {
    // 白名单直接放行
    const whiteList = ['/admin/login', '/admin/init']
    if (whiteList.includes(to.path)) {
      if (adminToken && to.path === '/admin/login') {
        next('/admin/dashboard')
      } else {
        next()
      }
      return // 结束
    }

    // 2. 有 Token，需要验证真伪
    if (adminToken) {
      try {
        // 在这里发请求验证 Token
        // 如果 Token 是假的，后端会返回 401/403，这里会报错进入 catch
        // 注意：为了避免每次点击菜单都请求一次后端，可以加一个全局变量判断是否已验证过
        // 但为了安全性，最简单的写法是每次进入后台都验一下（或者依靠 Layout 的 mounted）

        // 这里我们做一个简单的策略：
        // 只有当 store/全局变量里没有用户信息时，才去验证。
        // 由于我们没用 Pinia，这里直接调接口验证是最稳妥的“强校验”。
        await getAdminInfo()

        // 没报错，说明 Token 是真的
        next()
      } catch (error) {
        // 报错了，说明 Token 是假的或过期的
        console.warn('Token 校验失败，强制登出')
        localStorage.removeItem('admin_token') // 删掉假 Token
        localStorage.removeItem('token')
        ElMessage.error('身份验证失败，请重新登录')
        next('/admin/login')
      }
    } else {
      // 没 Token
      next('/admin/login')
    }
  } else {
    // 前台页面放行
    next()
  }
})

export default router
