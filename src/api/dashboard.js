import request from '@/request'

/**
 * @typedef {Object} DashboardOverview
 * @property {string} today 北京时间当天日期（YYYY-MM-DD）
 * @property {string} dueThrough 租约到期统计截止日（含当天）
 * @property {number} todayWaitingCount 今日待看房预约数
 * @property {{total: number, published: number, rentable: number}} rooms 房间总数、已发布数、可出租数
 * @property {{expiring: number, renewing: number, withdrawing: number}} agreements 30 天内到期、待确认续约、待确认退租的租约数
 * @property {Array<{date: string, count: number}>} appointmentTrend 近 30 天按预约日期统计的看房量，排除已取消预约
 * @property {Array<{id: string, appointmentTime: string, apartmentName: string|null, roomNumber: string|null, name: string|null}>} upcomingAppointments 从今天起按预约时间升序排列的前 5 条待看房记录
 */

/**
 * 获取管理端首页运营概览
 * @returns {Promise<{code: number, message: string, data: DashboardOverview}>}
 */
export function getDashboardOverview() {
  return request.get('/admin/dashboard/overview')
}
