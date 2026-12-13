import request from "@/request";

/**
 * @typedef {Object} SystemPost
 * @property {number|string} [id]   主键，不传就是新增
 * @property {string} postCode      岗位编码
 * @property {string} name          岗位名称
 * @property {string} description   岗位描述
 * @property {number} status        0 停用 1 正常
 */

//#region <岗位管理>
/**
 * 分页获取岗位信息
 * @param {Object} params
 * @param {number} params.pageNum
 * @param {number} params.pageSize
 * @returns {Promise<{code:number, message:string, data:{records:SystemPost[], total:number}}>}
 */
export function getPostList(params) {
  return request.get('/admin/system/post/page', {
    current: params.pageNum,
    size: params.pageSize,
  })
}

/**
 * 获取全部岗位列表
 * @returns {Promise<{code:number, message:string, data:SystemPost[]}>}
 */
export function getAllPostList() {
  return request.get('/admin/system/post/list')
}

/**
 * 根据id获取岗位信息
 * @param {number|string} id
 * @returns {Promise<{code:number, message:string, data:SystemPost}>}
 */
export function getPostById(id) {
  return request.get(`/admin/system/post/getById?id=${id}`)
}

/**
 * 保存或更新岗位信息
 * @param {SystemPost} data
 * @returns {Promise<{code:number, message:string}>}
 */
export function saveOrUpdatePost(data) {
  return request.post('/admin/system/post/saveOrUpdate', data)
}

/**
 * 根据岗位id修改状态
 * @param {number|string} id
 * @param {number} status 0 停用 1 正常
 * @returns {Promise<{code:number, message:string}>}
 */
export function updatePostStatusById(id, status) {
  return request.post(`/admin/system/post/updateStatusByPostId?id=${id}&status=${status}`)
}

/**
 * 根据id删除岗位
 * @param {number|string} id
 * @returns {Promise<{code:number, message:string}>}
 */
export function deletePostById(id) {
  return request.delete(`/admin/system/post/deleteById?id=${id}`)
}
//#endregion
