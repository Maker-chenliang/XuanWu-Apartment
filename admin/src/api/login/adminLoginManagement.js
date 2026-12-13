import request from "@/request";
/**
 * 登录
 * @param {object} params 后台管理系统登录信息
 * @param {string} params.username 用户名
 * @param {string} params.password 密码
 * @param {string} params.captchaKey 验证码key
 * @param {string} params.captchaCode 验证码code
 * @returns
 */
export function login(params) {
  return request.post(`/admin/login`, params);
}

/**
 * 获取图形验证码
 * @returns
 */
export function getCaptcha() {
  return request.get(`/admin/login/captcha`);
}

/**
 * 获取登陆用户个人信息
 * @returns
 */
export function getUserInfo() {
  return request.get(`/admin/info`);
}
