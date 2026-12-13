import request from "@/request";
//#region <预约看房管理>
/**
 * 根据 id 更新预约状态
 * @param {number|string} id
 * @param {number} status  1 待看房 2已取消 3 已看房
 * @returns {Promise<{code: number, message: string, data: null}>}
 */
export function updateAppointmentStatusById(id, status) {
  return request.post(`/admin/appointment/updateStatusById?id=${id}&status=${status}`)
}

/**
 * 根据条件分页查询预约信息
 * @param {Object} params
 * @param {number|string} [params.id] 预约 ID，精确查询单条预约
 * @param {string} [params.appointmentDate] 预约日期（YYYY-MM-DD）
 * @param {number|string} [params.appointmentStatus] 预约状态（1 待看房，2 已取消，3 已看房）
 * @param {number} params.pageNum               页码
 * @param {number} params.pageSize              每页条数
 * @param {number|string} [params.provinceId]   省份id
 * @param {number|string} [params.cityId]       城市id
 * @param {number|string} [params.districtId]   区域id
 * @param {number|string} [params.apartmentId]  公寓id
 * @param {string} [params.name]                用户姓名
 * @param {number} [params.phone]               用户手机号码
 */
export function getAppointmentList(params) {
  return request.get('/admin/appointment/page', {
    current: params.pageNum,
    size: params.pageSize,
    provinceId: params.provinceId,
    cityId: params.cityId,
    districtId: params.districtId,
    apartmentId: params.apartmentId,
    name: params.name,
    phone: params.phone,
    id: params.id,
    appointmentDate: params.appointmentDate,
    appointmentStatus: params.appointmentStatus,
  })
}
//#endregion
