import request from '@/utils/request' // 假设这是你的 axios 封装实例

/**
 * 1. 获取评论列表
 * @param {Object} params - { type, targetId, page, size }
 * @returns 包含 hotComments (热评) 和 latestComments (最新) 的对象
 */
export function getCommentList(params) {
  return request({
    url: '/api/comment/list',
    method: 'get',
    params // 会自动序列化为 ?type=SONG&targetId=123...
  })
}

/**
 * 2. 发送评论 (支持主评论和回复)
 * @param {Object} data - { type, targetId, content, parentId }
 */
export function sendComment(data) {
  return request({
    url: '/api/comment/add',
    method: 'post',
    data
  })
}

/**
 * 点赞/取消点赞切换 (匹配后端新的 PutMapping)
 * @param {String} commentId - 评论的 MongoDB ID
 */
export function toggleLike(commentId) {
  return request({
    // 🔥 这里的路径必须和后端 @PutMapping 保持一致
    url: `/api/comment/${commentId}/toggleLike`,
    method: 'put' // 注意这里从 post 改成了 put
  })
}

/**
 * 4. 删除我的评论
 * @param {String} id - 评论 ID
 */
export function deleteMyComment(id) {
  return request({
    url: `/api/comment/${id}`,
    method: 'delete'
  })
}


// 提交举报到 MySQL 接口
export function submitReport(data) {
  return request({
    url: '/api/reports/submit',
    method: 'post',
    data // { commentId, reason }
  })
}