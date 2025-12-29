import request from '@/utils/request'

// 管理员登录
export function adminLogin(data) {
  return request({ url: '/admin/auth/login', method: 'post', data })
}

// 获取当前管理员信息
export function getAdminInfo() {
  return request({
    url: '/admin/auth/info',
    method: 'get',
  })
}
// 初始化管理员
export function createAdmin(data) {
  return request({ url: '/admin/auth/create-test', method: 'post', data })
}
// 获取歌曲列表
export function getSongList(params) {
  return request({ url: '/admin/songs', method: 'get', params })
}
// 批量审核
export function auditSongs(data) {
  return request({ url: '/admin/songs/audit', method: 'put', data })
}

// 新增歌曲
export function addSong(data) {
  return request({ url: '/admin/songs', method: 'post', data })
}

// 更新歌曲 (编辑/下架)
export function updateSong(data) {
  return request({ url: '/admin/songs', method: 'put', data })
}

// 删除歌曲
export function deleteSong(id) {
  return request({ url: `/admin/songs/${id}`, method: 'delete' })
}

// 批量删除
export function deleteBatchSongs(ids) {
  return request({
    url: '/admin/songs/batch',
    method: 'delete',
    data: ids,
  })
}

// 6. 获取仪表盘统计数据
export function getDashboardStats() {
  return request({
    url: '/admin/stats',
    method: 'get',
  })
}

// 6. 搜索歌手
export function searchArtists(keyword) {
  return request({
    url: '/admin/artists/search',
    method: 'get',
    params: { keyword },
  })
}

// --- 歌手管理 ---
export function getArtistList(params) {
  return request({ url: '/admin/artists', method: 'get', params })
}

export function addArtist(data) {
  return request({ url: '/admin/artists', method: 'post', data })
}

export function updateArtist(data) {
  return request({ url: '/admin/artists', method: 'put', data })
}

export function deleteArtist(id) {
  return request({ url: `/admin/artists/${id}`, method: 'delete' })
}

// 批量删除歌手
export function deleteBatchArtists(ids) {
  return request({
    url: '/admin/artists/batch',
    method: 'delete',
    data: ids
  })
}

// 批量导入歌手
export function importArtists(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/admin/artists/import',
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// --- 用户管理 ---

// 获取用户列表
export function getUserList(params) {
  return request({ url: '/admin/users', method: 'get', params })
}

// 修改用户状态 (status: 0禁用 1正常)
export function updateUserStatus(id, status) {
  return request({
    url: `/admin/users/${id}/status`,
    method: 'put',
    params: { status }, // 使用 query param 传参
  })
}

// 重置用户密码
export function resetUserPassword(id, password) {
  return request({
    url: `/admin/users/${id}/password`,
    method: 'put',
    params: { password } // Query 参数传递
  })
}

// 获取日志列表
export function getLogList(params) {
  return request({ url: '/admin/logs', method: 'get', params })
}

// 批量导入歌曲
// export function importSongs(file) {
//   const formData = new FormData()
//   formData.append('file', file)
//   console.log(formData)

//   return request({
//     url: '/admin/songs/import',
//     method: 'post',
//     data: formData,
//     headers: { 'Content-Type': 'multipart/form-data' },
//   })
// }

// 批量导入歌曲
export function importSongs(file, onProgress) { // 增加进度回调
  const formData = new FormData()
  formData.append('file', file)
  
  return request({
    url: '/admin/songs/import',
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 1000 * 60 * 30, // 🔥 设置为 30 分钟超时，防止网络断开
    // Axios 上传进度回调
    onUploadProgress: (progressEvent) => {
      if (onProgress && progressEvent.total) {
        const percent = Math.round((progressEvent.loaded * 100) / progressEvent.total)
        onProgress(percent)
      }
    }
  })
}

// 手动上传文件 (带元数据)
export function uploadFile(fileObj, category, artist, album, name) {
  const formData = new FormData()
  formData.append('file', fileObj)
  formData.append('category', category)
  formData.append('artist', artist || 'unknown')
  formData.append('album', album || 'single')
  // 🔥 传给后端
  formData.append('name', name || '') 
  
  return request({
    url: '/common/upload',
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}


// --- 运营管理 ---

// 获取列表 (支持参数)
export function getBannerList(params) { 
  return request({ url: '/admin/operation/banners', method: 'get', params }) 
}

// 新增
export function addBanner(data) { 
  return request({ url: '/admin/operation/banners', method: 'post', data }) 
}

// 更新 (编辑)
export function updateBanner(data) { 
  return request({ url: '/admin/operation/banners', method: 'put', data }) 
}

// 修改状态
export function updateBannerStatus(id, status) { 
  return request({ url: `/admin/operation/banners/${id}/status`, method: 'put', params: { status } }) 
}

// 删除
export function deleteBanner(id) { 
  return request({ url: `/admin/operation/banners/${id}`, method: 'delete' }) 
}

// --- 举报管理 ---
export function getReportList(params) { return request({ url: '/admin/reports', method: 'get', params }) }
export function handleReport(id, status, remark) { 
  return request({ url: `/admin/reports/${id}`, method: 'put', params: { status, remark } }) 
}

// --- 导出 (注意：导出是下载文件，不需要 axios 拦截器处理 JSON，直接用 window.open 或 Blob) ---
// 这里我们仅定义 URL 常量，供页面直接调用
export const EXPORT_SONG_URL = '/api/admin/songs/export'
export function exportSongs() {
  return request({
    url: '/admin/songs/export',
    method: 'get',
    responseType: 'blob' // 关键
  })
}

// 导出歌手
export function exportArtists() {
  return request({
    url: '/admin/artists/export',
    method: 'get',
    responseType: 'blob' // 🔥 必填
  })
}

// 导出用户
export function exportUsers() {
  return request({
    url: '/admin/users/export',
    method: 'get',
    responseType: 'blob' // 🔥 必填
  })
}

// 下载歌曲模板
export function getSongTemplate() {
  return request({
    url: '/admin/songs/template',
    method: 'get',
    responseType: 'blob' // 🔥 必填，否则文件损坏
  })
}

// 下载歌手模板
export function getArtistTemplate() {
  return request({
    url: '/admin/artists/template',
    method: 'get',
    responseType: 'blob' // 🔥 必填
  })
}



// 1. 提交导入任务 (返回 taskId)
export function importSongsTask(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/admin/songs/import',
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 2. 查询进度
export function getTaskProgress(taskId) {
  return request({
    url: '/admin/tasks/progress',
    method: 'get',
    params: { taskId }
  })
}


// 专辑远程搜索 (用于歌曲编辑弹窗)
export function searchAlbums(keyword) {
  return request({
    url: '/admin/album/search',
    method: 'get',
    params: { keyword }
  })
}

// 获取专辑分页 (用于专辑管理页面)
export function getAlbumList(params) {
  return request({
    url: '/admin/album/list',
    method: 'get',
    params
  })
}