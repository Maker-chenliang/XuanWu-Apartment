<template>
  <div class="container">
    <div v-if="dashboardFilter">
      <el-tag closable @close="clearDashboardFilter">{{ dashboardFilter.label }}</el-tag>
    </div>
    <div class="top">
      <span>
        姓名：
        <el-input v-model="name" placeholder="请输入姓名" clearable style="width: 240px" />
      </span>
      <span>
        手机号：
        <el-input v-model="phone" placeholder="请输入手机号" clearable style="width: 240px" />
      </span>
      <span>
        房间号：
        <el-input v-model="roomNumber" placeholder="请输入房间号" clearable style="width: 240px" />
      </span>
      <span>
        省份： <el-select clearable v-model="province" value-key="id" placeholder="请选择省份" style="width: 240px">
          <el-option v-for="item in optionsProvince" :key="item.id" :label="item.name" :value="item" />
        </el-select>
      </span>
      <span>
        城市： <el-select clearable v-model="city" value-key="id" placeholder="请选择城市" style="width: 240px">
          <el-option v-for="item in optionsCity" :key="item.id" :label="item.name" :value="item" />
        </el-select>
      </span>
      <span>
        区域： <el-select clearable v-model="district" value-key="id" placeholder="请选择区域" style="width: 240px">
          <el-option v-for="item in optionsArea" :key="item.id" :label="item.name" :value="item" />
        </el-select>
      </span><span>
        公寓： <el-select clearable v-model="apartment" value-key="id" placeholder="请选择公寓" style="width: 240px">
          <el-option v-for="item in optionApartment" :key="item.id" :label="item.name" :value="item" />
        </el-select>
      </span>

    </div>
    <div class="top-next">
      <el-button type="primary" :icon="Search" @click="filter">筛选</el-button>
      <el-button :icon="Delete" @click="reset">重置</el-button>
    </div>
    <div class="bottom">
      <span>
        <el-button :icon="Plus" type="primary" @click="add">新增租约</el-button>
      </span>
      <span class="bottom-actions">
        <el-tooltip content="刷新" placement="bottom" effect="dark">
          <el-icon size="20px" class="action-icon" @click="filter">
            <Refresh />
          </el-icon>
        </el-tooltip>


        <el-popover trigger="click" placement="bottom-end" :width="160">
          <template #reference>
            <span class="action-icon">
              <el-tooltip content="列设置" placement="bottom" effect="dark">
                <el-icon size="20px">
                  <setting />
                </el-icon>
              </el-tooltip>
            </span>
          </template>
          <!-- v-for 和 v-if 不能写在同一个标签上，套一层 <template> -->
          <template v-for="col in colums" :key="col.prop">
            <el-checkbox v-if="!col.hideInSetting" v-model="col.visible" class="col-toggle">
              {{ col.label }}
            </el-checkbox>
          </template>
        </el-popover>
      </span>
    </div>


    <CommonTable :data="tableData" :loading="loading" :colums="colums" :total="total" v-model:current-page="currentPage"
      v-model:page-size="pageSize">
      <template #roomNumber="{ row }">
        {{ row.roomInfo?.roomNumber ?? '-' }}
      </template>
      <template #leasePeriod="{ row }">
        {{ row.leaseStartDate || '-' }} ~ {{ row.leaseEndDate || '-' }}
      </template>
      <template #paymentTypeId="{ row }">
        {{ row.paymentType?.name ?? '-' }}
      </template>
      <template #leaseTermId="{ row }">
        {{ row.leaseTerm ? `${row.leaseTerm.monthCount}${row.leaseTerm.unit ?? ''}` : '-' }}
      </template>
      <template #sourceType="{ row }">
        {{ getSourceTypeText(row.sourceType) }}
      </template>
      <template #agreementStatus="{ row }">
        <el-tag :type="row.status === 2 ? 'success' : ([3, 4, 6].includes(row.status) ? 'info' : 'warning')">{{
          getStatusText(row.status)
          }}</el-tag>
      </template>
      <template #action="{ row }">
        <div style="display: flex;flex-wrap: nowrap;align-items: center;justify-content: center;">
          <el-button type="success" :icon="Edit" @click="edit(row)">编辑</el-button>
          <el-button :icon="Delete" type="danger" @click="remove(row)">删除</el-button>
          <el-button v-if="row.status === 1 || row.status === 5 || row.status === 7" :icon="WarningFilled"
            type="warning" @click="changeStatus(row)">{{ getStatusMessage(row.status) }}</el-button>

        </div>
      </template>
    </CommonTable>


  </div>
</template>
<script setup>
import { ref, watch, onMounted, reactive } from 'vue';
import { ElMessageBox, ElMessage } from 'element-plus';
import {
  Delete,
  Plus,
  Search,
  Setting,
  Refresh,
  Edit,
  WarningFilled
} from '@element-plus/icons-vue'
import {
  getProvinceList,
  getCityList,
  listDistrictInfoByCityId,

} from '@/api/apartment/apartment';
import CommonTable from '@/components/commonTable.vue';
import router from '@/router';
import { listState } from '@/stores/listState';
import { isDateQuery, useDashboardFilter } from '@/router/useDashboardFilter'
import { getApartmentListByDistrictId, } from '@/api/apartment/roomManagement';
import { deleteAgreementById, getAgreementList, updateAgreementStatusById } from '@/api/rentManagement/agreementManagement';
const add = () => router.push({ name: 'addOrEditAgreement' })
const edit = (row) => router.push({ name: 'addOrEditAgreement', params: { id: row.id } })
const remove = ((row) => {
  ElMessageBox.confirm(
    '确定要删除该租约信息?',
    '警告',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    }
  )
    .then(async () => {
      await deleteAgreementById(row.id)
      ElMessage({
        type: 'success',
        message: '删除成功',
      })
      await loadTableData()

    })
    .catch((err) => {
      if (err === 'cancel') ElMessage({ type: 'info', message: '取消删除' })
    })
})
const getStatusMessage = (status) => {
  if (status === 1) return '取消该租约'
  if (status === 5) return '确认退租'
  if (status === 7) return '确认续约'
  return ''
}

const getNextStatus = (status) => {
  if (status === 1) return 3
  if (status === 5) return 6
  if (status === 7) return 2
  return null
}

const changeStatus = ((row) => {
  const { id, status: expectedStatus } = row
  const nextStatus = getNextStatus(expectedStatus)
  if (nextStatus == null) return
  ElMessageBox.confirm(
    '确定执行该操作?',
    '警告',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    }
  )
    .then(async () => {
      await updateAgreementStatusById(id, nextStatus, expectedStatus)
      await loadTableData()
    })

})

const name = ref(null)
const roomNumber = ref(null)
const phone = ref(null)
const province = ref(null)
const city = ref(null)
const district = ref(null)
const apartment = ref(null)

const optionsProvince = ref([])
const optionsCity = ref([])
const optionsArea = ref([])
const optionApartment = ref([])

const tableData = ref([])
const loading = ref(false)
let requestVersion = 0


const isFiltered = ref(false)


const filter = (() => {
  isFiltered.value = true
  if (currentPage.value !== 1) currentPage.value = 1
  else loadTableData()
})


const reset = (() => {
  province.value = null
  city.value = null
  district.value = null
  apartment.value = null
  name.value = null
  phone.value = null
  roomNumber.value = null
  isFiltered.value = false
  if (currentPage.value !== 1) currentPage.value = 1
  else loadTableData()
})


onMounted(() => {
  loadProvince()
  loadTableData()
})

//状态码转换
const SOURCE_TYPE_TEXT = { 1: '新签', 2: '续约' }

const AGREEMENT_STATUS_TEXT = {
  1: '签约待确认',
  2: '已签约',
  3: '已取消',
  4: '已到期',
  5: '退租待确认',
  6: '已退租',
  7: '续约待确认',
}

const getSourceTypeText = (code) => SOURCE_TYPE_TEXT[code] ?? '-'
const getStatusText = (code) => AGREEMENT_STATUS_TEXT[code] ?? '-'


async function loadTableData() {
  const version = ++requestVersion
  loading.value = true
  try {
    const res = await getAgreementList({
      ...dashboardFilter.value?.params, // ...运算展开符
      pageNum: currentPage.value,
      pageSize: pageSize.value,
      provinceId: isFiltered.value ? province.value?.id : undefined,
      cityId: isFiltered.value ? city.value?.id : undefined,
      districtId: isFiltered.value ? district.value?.id : undefined,
      apartmentId: isFiltered.value ? apartment.value?.id : undefined,
      roomNumber: isFiltered.value ? roomNumber.value : undefined,
      name: isFiltered.value ? name.value : undefined,
      phone: isFiltered.value ? phone.value : undefined
    })

    if (version !== requestVersion) return
    tableData.value = res.data.records
    total.value = res.data.total
  } catch {
    // 拦截器已经弹过提示了
  } finally {
    if (version === requestVersion) loading.value = false
  }
}


const colums = reactive([
  { prop: 'name', label: '姓名', minWidth: 90 },
  { prop: 'phone', label: '手机号', minWidth: 90, showOverflowTooltip: true },
  { prop: 'roomNumber', label: '房间号', minWidth: 90, slot: 'roomNumber' },
  { prop: 'apartmentInfo.name', label: '签约公寓', minWidth: 90, showOverflowTooltip: true },
  { prop: 'apartmentInfo.provinceName', label: '所处省份', minWidth: 90 },
  { prop: 'apartmentInfo.cityName', label: '所处城市', minWidth: 90 },
  { prop: 'apartmentInfo.districtName', label: '所处区域', minWidth: 90 },
  { prop: 'leasePeriod', label: '租约周期', minWidth: 200, slot: 'leasePeriod' },//加上插槽，这一列不按字段取，把整行交给插槽
  { prop: 'rent', label: '租金（元/月）', minWidth: 90, },
  { prop: 'deposit', label: '押金', minWidth: 90 },
  { prop: 'paymentTypeId', label: '支付方式', minWidth: 90, slot: 'paymentTypeId' },
  { prop: 'leaseTermId', label: '租期（月）', minWidth: 90, slot: 'leaseTermId' },
  { prop: 'sourceType', label: '租约来源', minWidth: 90, slot: 'sourceType' },
  { prop: 'status', label: '租约状态', minWidth: 110, slot: 'agreementStatus' },
  { prop: 'action', label: '操作', minWidth: 330, fixed: 'right', slot: 'action', hideInSetting: true },
])
colums.forEach(col => {
  col.visible = true
})

async function loadProvince() {
  try {
    const res = await getProvinceList()
    optionsProvince.value = res.data
  } catch {
    // 拦截器已经弹过 ElMessage
  }
}


watch(province, async (val) => {
  city.value = null
  optionsCity.value = []
  if (!val?.id) return
  try {
    const res = await getCityList(val.id)
    optionsCity.value = res.data
  } catch { /* 拦截器已弹提示，这里不用管 */ }
})


watch(city, async (val) => {
  district.value = null
  optionsArea.value = []
  if (!val?.id) return
  try {
    const res = await listDistrictInfoByCityId(val.id)
    optionsArea.value = res.data
  } catch { /* 拦截器已弹提示，这里不用管 */ }
})


watch(district, async (val) => {
  apartment.value = null
  optionApartment.value = []
  if (!val?.id) return
  try {
    const res = await getApartmentListByDistrictId(val.id)
    optionApartment.value = res.data
  } catch { /* 拦截器已弹提示，这里不用管 */ }
})



const total = ref(0)
const currentPage = ref(listState.agreement.page)
const pageSize = ref(listState.agreement.size)

function resolveDashboardFilter({ status, expiringFrom, expiringThrough }) {
  if (status === '2' && isDateQuery(expiringFrom) && isDateQuery(expiringThrough)) {
    return { label: '30 天内到期', params: { status, expiringFrom, expiringThrough } }
  }
  if (status === '5' || status === '7') {
    return { label: status === '5' ? '待确认退租' : '待确认续约', params: { status } }
  }
  return null
}

const { dashboardFilter, clearDashboardFilter } =
  useDashboardFilter(resolveDashboardFilter, currentPage, loadTableData)


watch([currentPage, pageSize], async ([page, size]) => {
  listState.agreement.page = page
  listState.agreement.size = size
  loadTableData()
})


watch(() => listState.agreement.page, (page) => {
  if (page !== currentPage.value) currentPage.value = page
})

</script>
<style scoped>
.container {
  display: flex;
  gap: 16px;
  padding: 20px 24px;
  background-color: var(--el-bg-color);
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  flex-direction: column;
  flex-wrap: wrap;
  min-height: 0;
}

.top {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 20px 20px;
}

.top>span {
  display: flex;
  align-items: center;
  gap: 8px;
}

.top-next {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  flex-wrap: wrap;
  width: 100%;
  min-width: 0;
}

.bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
  width: 100%;
  min-width: 0;
}

.bottom-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}


.action-icon {
  display: inline-flex;
  align-items: center;
  cursor: pointer;
  color: var(--el-text-color-regular);
}

.action-icon:hover {
  color: var(--el-color-primary);
}


:deep(.el-table__empty-text) {
  width: auto;
  line-height: normal;
}


.pagination {
  justify-content: flex-end;
}


.col-toggle {
  display: block;
  margin-right: 0;
}
</style>
