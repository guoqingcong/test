import request from '@/utils/request'

/**
 * 发送验证码
 * @param {string} target 手机或邮箱
 * @param {string} type 业务类型: 'register' | 'login' | 'reset'
 */
export function sendCodeApi(target, type) {
  return request({
    url: '/auth/send-code',
    method: 'post',
    // 传参增加 type
    params: { target, type } 
  })
}
/**
 * 用户注册
 * @param {Object} data { email, phone, code, password }
 */
export function registerApi(data) {
  return request({
    url: '/auth/register',
    method: 'post',
    data
  })
}

/**
 * 用户登录
 * @param {Object} data { account, password }
 */
export function loginApi(data) {
  return request({
    url: '/auth/login',
    method: 'post',
    data
  })
}


/**
 * 重置密码
 * @param {Object} data { target, code, password }
 */
export function resetPasswordApi(data) {
  return request({
    url: '/auth/reset-password',
    method: 'post',
    data
  })
}

/**
 * 获取当前用户信息
 * (请求头会自动带上 Token)
 */
export function getUserInfo() {
  return request({
    url: '/auth/info',
    method: 'get'
  })
}