import {
  reactive
} from 'vue'

//列表分页状态,把页码和每页条数放在模块级对象里，
export const listState = reactive({
  apartment: {
    page: 1,
    size: 10
  },
  room: {
    page: 1,
    size: 10
  },
  agreement: {
    page: 1,
    size: 10
  },
  appoint: {
    page: 1,
    size: 10
  },
  customer: {
    page: 1,
    size: 10
  },
  post: {
    page: 1,
    size: 10
  },
  staff: {
    page: 1,
    size: 10
  }
})

// 菜单路径 → listState 里的键
const routeKeyMap = {
  '/apartmentManagement/apartmentManagement': 'apartment',
  '/apartmentManagement/roomManagement': 'room',
  '/leaseManagement/agreementManagement': 'agreement',
  '/leaseManagement/appointManagement': 'appoint',
  '/customerManagement': 'customer',
  '/system/postManagement': 'post',
  '/system/staffsManagement': 'staff',
}

// 点侧边栏时要把对应列表的分页重置回第一页。
// 只重置 page，不动 size —— 用户选的每页条数没必要跟着清
export function resetListState(path) {
  const key = routeKeyMap[path]
  if (key) listState[key].page = 1
}
