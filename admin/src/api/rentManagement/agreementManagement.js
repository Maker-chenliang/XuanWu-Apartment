import request from "@/request";



//#region <租约管理>
/**
 * 根据id更新租约状态
 * @param {number|string} id
 * @param {number} status 1签约待确认 2已签约 3已取消 4已到期 5退租待确认 6已退租 7续约待确认
 * @param {number} expectedStatus 操作发起时页面显示的租约状态
 * @returns {Promise<{code:number, message:string}>}
 */
export function updateAgreementStatusById(id, status, expectedStatus) {
  return request.post('/admin/agreement/updateStatusById', null, { params: { id, status, expectedStatus } })
}

/**
 * 保存或修改租约信息
 * @param {Agreement} data
 * @returns {Promise<{code:number, message:string}>}
 */
export function saveOrUpdateAgreement(data) {
  return request.post('/admin/agreement/saveOrUpdate', data)
}

/**
 * 根据条件分页查询租约列表
 * @param {Object} params
 * @param {number|string} [params.status] 租约状态（首页使用 2 已签约，5 退租待确认，7 续约待确认）
 * @param {string} [params.expiringFrom] 到期筛选起始日（YYYY-MM-DD），租约在该日须已开始且未到期或当天到期
 * @param {string} [params.expiringThrough] 到期筛选截止日（YYYY-MM-DD，含当天）
 * @param {number} params.pageNum               页码
 * @param {number} params.pageSize              每页条数
 * @param {number|string} [params.provinceId]   公寓所处省份id
 * @param {number|string} [params.cityId]       公寓所处城市id
 * @param {number|string} [params.districtId]   公寓所处区域id
 * @param {number|string} [params.apartmentId]  公寓id
 * @param {string} [params.roomNumber]          房间号
 * @param {string} [params.name]                用户姓名
 * @param {string} [params.phone]               用户手机号码
 * @returns {Promise<{code:number, message:string, data:{records:Agreement[], total:number}}>}
 */
export function getAgreementList(params) {
  return request.get('/admin/agreement/page', {
    current: params.pageNum,
    size: params.pageSize,
    provinceId: params.provinceId,
    cityId: params.cityId,
    districtId: params.districtId,
    apartmentId: params.apartmentId,
    roomNumber: params.roomNumber,
    name: params.name,
    phone: params.phone,
    status: params.status,
    expiringFrom: params.expiringFrom,
    expiringThrough: params.expiringThrough,
  })
}

/**
 * 根据id查询租约信息
 * @param {number|string} id
 * @returns {Promise<{code:number, message:string, data:Agreement}>}
 */
export function getAgreementById(id) {
  return request.get(`/admin/agreement/getById?id=${id}`)
}

/**
 * 根据id删除租约信息
 * @param {number|string} id
 * @returns {Promise<{code:number, message:string}>}
 */
export function deleteAgreementById(id) {
  return request.delete(`/admin/agreement/removeById?id=${id}`)
}
//#endregion
