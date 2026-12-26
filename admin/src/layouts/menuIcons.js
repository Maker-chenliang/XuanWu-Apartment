import { Clock, Document, Key, OfficeBuilding, Operation, Postcard, User, UserFilled } from '@element-plus/icons-vue'
import GridIcon from '@/components/GridIcon.vue'

export const menuIcons = {
  '/index': GridIcon,
  '/apartmentManagement/apartmentManagement': OfficeBuilding,
  '/apartmentManagement/roomManagement': Key,
  '/apartmentManagement/attributeManagement/attributeManagement': Operation,
  '/leaseManagement/appointManagement': Clock,
  '/leaseManagement/agreementManagement': Document,
  '/customerManagement': User,
  '/system/postManagement': Postcard,
  '/system/staffsManagement': UserFilled,
}
