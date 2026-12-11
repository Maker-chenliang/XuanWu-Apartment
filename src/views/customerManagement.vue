<template>
  <div class="container">
    <div class="top">
      <span>
        手机： <el-input v-model="phone" placeholder="请输入手机号" clearable style="width: 240px" />
      </span>
      <span>
        帐号状态： <el-select v-model="status" clearable placeholder="请选择帐号状态" style="width: 240px">
          <el-option label="正常" :value="1" />
          <el-option label="禁用" :value="0" />
        </el-select>
      </span>
    </div>

    <div class="top-next">
      <el-button type="primary" :icon="Search" @click="filter">搜索</el-button>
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
                  <Setting />
                </el-icon>
              </el-tooltip>
            </span>
          </template>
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
      <template #avatarUrl="{ row }">
        <el-image :src="row.avatarUrl" fit="cover" class="avatar" />
      </template>
      <template #status="{ row }">
        <el-switch :model-value="row.status" :active-value="1" :inactive-value="0"
          @change="(val) => changeStatus(row, val)" />
      </template>
    </CommonTable>
  </div>
</template>
<script setup>
import { ref, watch, onMounted, reactive } from 'vue';
import { ElMessage } from 'element-plus';
import { Delete, Search, Setting, Refresh } from '@element-plus/icons-vue';
import CommonTable from '@/components/commonTable.vue';
import { listState } from '@/stores/listState';
import { getUserList, updateUserStatusById } from '@/api/customerManagement';

const phone = ref(null)
const status = ref(null)

const tableData = ref([])
const loading = ref(false)

const isFiltered = ref(false)

const filter = (() => {
  isFiltered.value = true
  if (currentPage.value !== 1) currentPage.value = 1
  else loadTableData()
})

const reset = (() => {
  phone.value = null
  status.value = null
  isFiltered.value = false
  if (currentPage.value !== 1) currentPage.value = 1
  else loadTableData()
})

async function loadTableData() {
  loading.value = true
  try {
    const res = await getUserList({
      pageNum: currentPage.value,
      pageSize: pageSize.value,
      phone: isFiltered.value ? phone.value : undefined,
      status: isFiltered.value ? status.value : undefined,
    })

    tableData.value = res.data.records
    total.value = res.data.total
  } catch {
    // 拦截器已经弹过提示了
  } finally {
    loading.value = false
  }
}

async function changeStatus(row, val) {
  try {
    await updateUserStatusById(row.id, val)
    row.status = val
    ElMessage.success(val === 1 ? '已启用' : '已禁用')
  } catch {
    // 拦截器已经弹过提示了
  }
}

const total = ref(0)
const currentPage = ref(listState.customer.page)
const pageSize = ref(listState.customer.size)

watch([currentPage, pageSize], ([page, size]) => {
  listState.customer.page = page
  listState.customer.size = size
  loadTableData()
})

watch(() => listState.customer.page, (page) => {
  if (page !== currentPage.value) currentPage.value = page
})

const colums = reactive([
  { prop: 'nickname', label: '昵称', minWidth: 120, showOverflowTooltip: true },
  { prop: 'avatarUrl', label: '头像', minWidth: 100, slot: 'avatarUrl' },
  { prop: 'phone', label: '手机号', minWidth: 130 },
  { prop: 'status', label: '帐号状态', minWidth: 100, slot: 'status' },
])
colums.forEach(col => {
  col.visible = true
})

onMounted(() => {
  loadTableData()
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
  justify-content: flex-end;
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

.avatar {
  width: 40px;
  height: 40px;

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
