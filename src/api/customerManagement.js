import request from "@/request";

//#region <客户管理>
/**
 * 分页查询用户信息
 * @param {Object} params
 * @param {number} params.pageNum
 * @param {number} params.pageSize
 * @param {string} [params.phone]
 * @param {number} [params.status] 0 禁用 1 正常
 * @returns {Promise<{code:number, message:string, data:{records:Array, total:number}}>}
 */
export function getUserList(params) {
  return request.get('/admin/user/page', {
    current: params.pageNum,
    size: params.pageSize,
    phone: params.phone,
    status: params.status,
  })
}

/**
 * 根据用户id更新账号状态
 * @param {number|string} id
 * @param {number} status 0 禁用 1 正常
 * @returns {Promise<{code:number, message:string}>}
 */
export function updateUserStatusById(id, status) {
  return request.post(`/admin/user/updateStatusById?id=${id}&status=${status}`)
}
//#endregion
