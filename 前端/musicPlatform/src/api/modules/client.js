import request from '@/utils/request'

export function getMyPlaylists() {
  return request({ url: '/api/client/playlist/my', method: 'get' })
}

export function createPlaylist(title) {
  return request({
    url: '/api/client/playlist/create',
    method: 'post',
    data: { title },
  })
}

/**
 * 获取推荐歌单 (按播放量倒序)
 * @param {Number} limit 数量
 */
export function getRecommendPlaylists(limit = 10) {
  return request.get('/api/client/playlist/recommend', { 
    params: { limit } 
  })
}

// 添加歌曲到歌单 (支持批量)
export function addSongToPlaylist(playlistId, songIds) {
  // 兼容处理：如果传入的是单个数，转为数组
  const ids = Array.isArray(songIds) ? songIds : [songIds]
  
  return request({
    url: '/api/client/playlist/add-song',
    method: 'post',
    data: { 
      playlistId: playlistId, 
      songIds: ids // 🔥 字段名必须叫 songIds
    }
  })
}
// 获取歌单详情
export function getPlaylistDetail(id) {
  return request({
    url: `/api/client/playlist/${id}`,
    method: 'get',
  })
}

// 更新歌单 (改名、换封面)
export function updatePlaylist(data) {
  // data: { id, title, cover, description }
  return request({
    url: '/api/client/playlist/update',
    method: 'post',
    data
  })
}

// 增加歌单播放量
export function incrementPlaylistView(id) {
  return request({
    url: `/api/client/playlist/${id}/play`,
    method: 'post'
  })
}

/**
 * 删除歌单
 * @param {Long} id 歌单ID
 */
export function deletePlaylist(id) {
  return request({
    url: `/api/client/playlist/${id}`, // 使用 RESTful 风格的 DELETE
    method: 'delete'
  })
}

// 从歌单移除歌曲
export function removeSongFromPlaylist(playlistId, songId) {
  return request({
    url: '/api/client/playlist/remove-song',
    method: 'post',
    data: { playlistId, songId }
  })
}

// 拉取云端队列
export function getRemoteQueues() {
  return request({ url: '/api/client/player/sync', method: 'get' })
}

// 同步队列到云端
export function syncRemoteQueues(data) {
  // data: { queueData: [...], currentId: '...' }
  return request({ url: '/api/client/player/sync', method: 'post', data })
}

/**
 * 通用文件上传
 * @param {File} file - 文件对象 (input.files[0])
 * @returns {Promise} 包含 url 和 duration 的响应对象
 */
export function uploadFile(file) {
  const formData = new FormData()
  formData.append('file', file)
  
  // 如果需要分类，可以带上 category 参数，例如 'cover' 或 'song'
  // formData.append('category', 'cover') 

  return request({
    url: '/common/upload', // 对应后端 UploadController 的接口
    method: 'post',
    data: formData,
    // 🔥 必须设置 headers，让浏览器自动处理 boundary
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

/**
 * 获取新歌速递
 * @param {String} paramsJson 筛选条件的 JSON 字符串，例如 '{"语种":"华语"}'
 */
export function getNewSongs(paramsJson) {
  return request.get('/api/client/song/new', {
    params: {
      // 后端参数名是 params，所以这里是 params: paramsJson
      params: paramsJson 
    }
  })
}

// 增加歌曲播放量
export function incrementSongPlayCount(id) {
  return request({
    url: `/api/client/song/${id}/play`,
    method: 'post'
  })
}


/**
 * 全量搜索接口
 * @param {String} keyword 搜索关键词
 * @param {String} type 搜索类型: songs(单曲), artists(歌手), playlists(歌单)
 * @param {Number} page 当前页码
 */
// export function searchAll(keyword, type = 'songs', page = 1) {
//   return request({
//     url: '/api/client/search',
//     method: 'get',
//     params: {
//       keyword,
//       type,
//       page,
//       size: 20 // 每页显示数量
//     }
//   })
// }

export function searchAll(params) {
  return request({ url: '/api/client/search', method: 'get', params })
}

/**
 * 搜索建议接口（用于输入框实时下拉）
 */
export function getSearchSuggest(keyword) {
  return request({
    url: '/api/client/search/suggest',
    method: 'get',
    params: { keyword }
  })
}


// 获取歌手详情 (包含基本信息、热门歌曲、相似歌手)
export function getArtistDetail(id) {
  return request({
    url: `/api/client/artist/${id}`,
    method: 'get'
  })
}

// 获取歌手的专辑列表
export function getArtistAlbums(id) {
  return request({
    url: `/api/client/artist/${id}/albums`,
    method: 'get'
  })
}

export function getAlbumDetail(id) {
  return request({
    url: `/api/client/album/${id}`, // 必须与后端 ClientAlbumController 的路径一致
    method: 'get'
  })
}