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

    <!-- 改 -->
    <CommonTable :data="tableData" :loading="loading" :colums="colums" :total="total" v-model:current-page="currentPage"
      v-model:page-size="pageSize">
      <template #isAppoint="{ row }">
        <el-tag :type="row.appointmentStatus === 1 ? 'success' : (row.appointmentStatus !== 2 ? 'info' : 'warning')">
          {{ row.appointmentStatus === 1 ? '待看房' : (row.appointmentStatus === 2 ? '已取消' : '已看房') }}
        </el-tag>
      </template>
      <template #action="{ row }">
        <div style="display: flex;flex-wrap: nowrap;align-items: center;justify-content: center;">
          <el-button :type="row.appointmentStatus === 1 ? 'primary' : 'info'" :icon="Pointer" @click="changeStatus(row)"
            :disabled="row.appointmentStatus !== 1">带看</el-button>
        </div>
      </template>
    </CommonTable>


  </div>
</template>
<script setup>
import { ref, watch, onMounted, reactive, } from 'vue';
import { ElMessage } from 'element-plus';
import {
  Delete,
  Search,
  Setting,
  Refresh,

  Pointer,
} from '@element-plus/icons-vue'
import {
  getProvinceList,
  getCityList,
  listDistrictInfoByCityId,
} from '@/api/apartment/apartment';
import CommonTable from '@/components/commonTable.vue';

import { listState } from '@/stores/listState';
import { isDateQuery, useDashboardFilter } from '@/router/useDashboardFilter'
import { getAppointmentList, updateAppointmentStatusById } from '@/api/rentManagement/appointManagement';
import { getApartmentListByDistrictId } from '@/api/apartment/roomManagement';

const changeStatus = (async (row) => {
  try {
    await updateAppointmentStatusById(row.id, 3)
    ElMessage.success("已带看")
    loadTableData()
  } catch {
    //同上
  }
})

const province = ref(null)
const city = ref(null)
const district = ref(null)
const apartment = ref(null)
const name = ref(null)
const phone = ref(null)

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
  name.value = null
  phone.value = null
  province.value = null
  city.value = null
  district.value = null
  apartment.value = null
  isFiltered.value = false
  if (currentPage.value !== 1) currentPage.value = 1
  else loadTableData()
})


onMounted(() => {
  loadProvince()
  loadTableData()
})


async function loadTableData() {
  const version = ++requestVersion
  loading.value = true
  try {
    const res = await getAppointmentList({
      ...dashboardFilter.value?.params,
      pageNum: currentPage.value,
      pageSize: pageSize.value,
      provinceId: isFiltered.value ? province.value?.id : undefined,
      cityId: isFiltered.value ? city.value?.id : undefined,
      districtId: isFiltered.value ? district.value?.id : undefined,
      apartmentId: isFiltered.value ? apartment.value?.id : undefined,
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

// 表格列配置。加列/删列/改标题宽度/控制显隐
const colums = reactive([
  { prop: 'name', label: '姓名', minWidth: 90 },
  { prop: 'phone', label: '手机号', minWidth: 90, showOverflowTooltip: true },
  { prop: 'apartmentInfo.provinceName', label: '所处省份', minWidth: 90 },
  { prop: 'apartmentInfo.cityName', label: '所处城市', minWidth: 90 },
  { prop: 'apartmentInfo.districtName', label: '所处区域', minWidth: 90 },
  { prop: 'apartmentInfo.name', label: '所处公寓', minWidth: 90, showOverflowTooltip: true },
  { prop: 'roomNumber', label: '预约的房间号', minWidth: 90 },
  { prop: 'appointmentTime', label: '预约时间', minWidth: 100, showOverflowTooltip: true },
  { prop: 'additionalInfo', label: '备注信息', minWidth: 100 },
  { prop: 'appointmentStatus', label: '预约状态', minWidth: 100, slot: 'isAppoint' },
  { prop: 'action', label: '操作', minWidth: 200, fixed: 'right', slot: 'action', hideInSetting: true },
])
// 统一补 visible，省得上面每一列都写一遍
colums.forEach(col => {
  col.visible = true
})

async function loadProvince() {
  try {
    const res = await getProvinceList()
    optionsProvince.value = res.data
  } catch {
    // 拦截器已经弹过 ElMessage 了，这儿不用再处理
  }
}

//省份一变就重新拉城市
watch(province, async (val) => {
  city.value = null
  optionsCity.value = []
  if (!val?.id) return
  try {
    const res = await getCityList(val.id)
    optionsCity.value = res.data
  } catch { /* 拦截器已弹提示，这里不用管 */ }
})

// 城市一变就重新拉区域
watch(city, async (val) => {
  district.value = null
  optionsArea.value = []
  if (!val?.id) return
  try {
    const res = await listDistrictInfoByCityId(val.id)
    optionsArea.value = res.data
  } catch { /* 拦截器已弹提示，这里不用管 */ }
})

// 区域一变就重新拉公寓
watch(district, async (val) => {
  apartment.value = null
  optionApartment.value = []
  if (!val?.id) return
  try {
    const res = await getApartmentListByDistrictId(val.id)
    optionApartment.value = res.data
  } catch { /* 拦截器已弹提示，这里不用管 */ }
})


// 分页。total 是「总条数」——接口返回的全量条数，不是当前页的条数，
const total = ref(0)
const currentPage = ref(listState.appoint.page)
const pageSize = ref(listState.appoint.size)

function resolveDashboardFilter({ appointmentId, appointmentDate }) {
  if (typeof appointmentId === 'string' && /^\d+$/.test(appointmentId)) {
    return { label: `预约 #${appointmentId}`, params: { id: appointmentId } }
  }
  if (isDateQuery(appointmentDate)) {
    return { label: `${appointmentDate} 待看房`, params: { appointmentDate, appointmentStatus: 1 } }
  }
  return null
}

const { dashboardFilter, clearDashboardFilter } =
  useDashboardFilter(resolveDashboardFilter, currentPage, loadTableData)


watch([currentPage, pageSize], async ([page, size]) => {
  listState.appoint.page = page
  listState.appoint.size = size
  loadTableData()
})

// 点侧边栏会把 listState 里的页码重置成 1。
// 如果点的正好是当前页，组件不会重建，这里负责把变化同步进来
watch(() => listState.appoint.page, (page) => {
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
  flex-wrap: wrap;
  gap: 10px;
  width: 100%;
  min-width: 0;
  justify-content: flex-end;

}

.bottom-actions {
  display: flex;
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
