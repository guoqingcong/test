import { createRouter, createWebHistory } from 'vue-router'
import { getAdminInfo } from '@/api/modules/admin'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/userStore'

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
      {
        path: '/user/home/:id', // 支持查看他人主页
        name: 'UserHome',
        component: () => import('@/views/client/UserHome.vue'),
      },
      {
        path: '/user/home', // 支持点击“我的主页”直接跳转
        name: 'MyHome',
        component: () => import('@/views/client/UserHome.vue'),
      },
      {
        path: '/user/level/:id',
        name: 'UserLevel',
        component: () => import('@/views/client/UserLevel.vue'),
        meta: { title: '等级中心' },
      },
      {
        path: '/user/message/:id',
        name: 'UserMessage',
        component: () => import('@/views/client/Message.vue'),
        meta: { title: '我的消息' },
      },
      {
        path: 'search',
        component: () => import('../views/client/Search.vue'),
      },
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

router.beforeEach((to, from, next) => {
  const userStore = useUserStore()
  const whiteList = [
    '/login',
    '/register',
    '/home',
    '/admin/login',
    '/admin/init',
    '/forgot-password',
    '/admin/auth/create-test',
  ]

  // 🔥 优化：如果是去登录页，直接放行，不要做任何 Store 判断或异步操作
  if (whiteList.includes(to.path)) {
    return next()
  }

  const hasToken = !!userStore.token
  if (!hasToken) {
    ElMessage.warning('请先登录')
    return next(`/login?redirect=${to.path}`)
  }

  next()
})
export default router
