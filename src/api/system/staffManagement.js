import request from "@/request";

/**
 * @typedef {Object} SystemUser
 * @property {number|string} [id]   主键，不传就是新增
 * @property {string} username      用户名
 * @property {string} [password]    密码，编辑时留空表示不修改
 * @property {string} name          员工姓名
 * @property {number} type          0 管理员 1 普通用户 3 超级管理员
 * @property {string} phone         手机号码
 * @property {number|string} postId 岗位id
 * @property {number} status        0 停用 1 正常
 */

//#region <员工管理>
/**
 * 根据条件分页查询后台用户列表
 * @param {Object} params
 * @param {number} params.pageNum
 * @param {number} params.pageSize
 * @param {string} [params.name]
 * @param {string} [params.phone]
 * @returns {Promise<{code:number, message:string, data:{records:Array, total:number}}>}
 */
export function getStaffList(params) {
  return request.get('/admin/system/user/page', {
    current: params.pageNum,
    size: params.pageSize,
    name: params.name,
    phone: params.phone,
  })
}

/**
 * 根据ID查询后台用户信息
 * @param {number|string} id
 * @returns {Promise<{code:number, message:string, data:SystemUser}>}
 */
export function getStaffById(id) {
  return request.get(`/admin/system/user/getById?id=${id}`)
}

/**
 * 保存或更新后台用户信息
 * @param {SystemUser} data
 * @returns {Promise<{code:number, message:string}>}
 */
export function saveOrUpdateStaff(data) {
  return request.post('/admin/system/user/saveOrUpdate', data)
}

/**
 * 判断后台用户名是否可用
 * @param {string} username
 * @returns {Promise<{code:number, message:string, data:boolean}>} data 为 true 表示可用
 */
export function isUsernameAvailable(username) {
  return request.get(
    `/admin/system/user/isUserNameAvailable?username=${encodeURIComponent(username)}`)
}

/**
 * 根据ID修改后台用户状态
 * @param {number|string} id
 * @param {number} status 0 停用 1 正常
 * @returns {Promise<{code:number, message:string}>}
 */
export function updateStaffStatusById(id, status) {
  return request.post(`/admin/system/user/updateStatusByUserId?id=${id}&status=${status}`)
}

/**
 * 根据ID删除后台用户信息
 * @param {number|string} id
 * @param {string} password 当前登录密码
 * @returns {Promise<{code:number, message:string}>}
 */
export function deleteStaffById(id, password) {
  return request.delete('/admin/system/user/deleteById', { password }, { params: { id } })
}
//#endregion

//#region <个人信息>
/**
 * 获取当前登录用户的个人信息。
 * @returns {Promise<{code:number, message:string, data:SystemUser & {postName:string}}>}
 */
export function getMyInfo() {
  return request.get('/admin/system/user/myInfo')
}

/**
 * 修改当前登录用户的个人信息。
 * @param {SystemUser} data
 * @returns {Promise<{code:number, message:string}>}
 */
export function updateMyInfo(data) {
  return request.post('/admin/system/user/updateMyInfo', data)
}
//#endregion
