<template>
  <div class="container">
    <div class="bottom">
      <span>
        <el-button type="primary" :icon="Plus" @click="openAdd">添加</el-button>
      </span>
      <span class="bottom-actions">
        <el-tooltip content="刷新" placement="bottom" effect="dark">
          <el-icon size="20px" class="action-icon" @click="loadTableData">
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
      <template #index="{ index }">
        {{ (currentPage - 1) * pageSize + index + 1 }}
      </template>
      <template #status="{ row }">
        <el-switch :model-value="row.status" :active-value="1" :inactive-value="0"
          @change="(val) => changeStatus(row, val)" />
      </template>
      <template #action="{ row }">
        <div style="display: flex;flex-wrap: nowrap;align-items: center;justify-content: center;">
          <el-button type="success" :icon="Edit" @click="openEdit(row)">编辑</el-button>
          <el-button type="danger" :icon="Delete" @click="remove(row)">删除</el-button>
        </div>

      </template>
    </CommonTable>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="500" @open="formRef?.clearValidate()">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="岗位名称" prop="name">
          <el-input v-model="form.name" placeholder="请填写岗位名称" clearable />
        </el-form-item>
        <el-form-item label="岗位编码" prop="postCode">
          <el-input v-model="form.postCode" placeholder="请填写岗位编码" clearable />
        </el-form-item>
        <el-form-item label="岗位描述" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="请填写岗位描述" clearable />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">正常</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="submitting" @click="submit">确定</el-button>
          <el-button @click="dialogVisible = false">取消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>
<script setup>
import { ref, watch, onMounted, reactive } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Plus, Edit, Delete, Setting, Refresh } from '@element-plus/icons-vue';
import CommonTable from '@/components/commonTable.vue';
import { listState } from '@/stores/listState';
import { getPostList, saveOrUpdatePost, updatePostStatusById, deletePostById } from '@/api/system/postManagement';

const tableData = ref([])
const loading = ref(false)

const dialogVisible = ref(false)
const dialogTitle = ref('新增')
const submitting = ref(false)
const formRef = ref()
const editingId = ref(null)

const form = reactive({
  name: '',
  postCode: '',
  description: '',
  status: 1,
})

const rules = {
  name: [{ required: true, message: '请填写岗位名称', trigger: 'blur' }],
  postCode: [{ required: true, message: '请填写岗位编码', trigger: 'blur' }],
  description: [{ required: true, message: '请填写岗位描述', trigger: 'blur' }],
}

function openAdd() {
  editingId.value = null
  dialogTitle.value = '新增'
  form.name = ''
  form.postCode = ''
  form.description = ''
  form.status = 1
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  dialogTitle.value = '编辑'
  form.name = row.name
  form.postCode = row.postCode
  form.description = row.description
  form.status = row.status
  dialogVisible.value = true
}

async function submit() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  submitting.value = true
  try {
    await saveOrUpdatePost({
      id: editingId.value,
      name: form.name,
      postCode: form.postCode,
      description: form.description,
      status: form.status,
    })
    ElMessage.success(editingId.value == null ? '新增成功' : '修改成功')
    dialogVisible.value = false
    loadTableData()
  } catch {
    // 拦截器已经弹过提示了
  } finally {
    submitting.value = false
  }
}

async function changeStatus(row, val) {
  try {
    await updatePostStatusById(row.id, val)
    row.status = val
    ElMessage.success(val === 1 ? '已启用' : '已停用')
  } catch {
    // 拦截器已经弹过提示了
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除「${row.name}」岗位吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  try {
    await deletePostById(row.id)
    ElMessage.success('删除成功')
    loadTableData()
  } catch {
    // 拦截器已经弹过提示了
  }
}

async function loadTableData() {
  loading.value = true
  try {
    const res = await getPostList({
      pageNum: currentPage.value,
      pageSize: pageSize.value,
    })
    tableData.value = res.data.records
    total.value = res.data.total
  } catch {
    // 拦截器已经弹过提示了
  } finally {
    loading.value = false
  }
}

const total = ref(0)
const currentPage = ref(listState.post.page)
const pageSize = ref(listState.post.size)

watch([currentPage, pageSize], ([page, size]) => {
  listState.post.page = page
  listState.post.size = size
  loadTableData()
})

watch(() => listState.post.page, (page) => {
  if (page !== currentPage.value) currentPage.value = page
})

const colums = reactive([
  { prop: 'index', label: '序号', width: 80, slot: 'index', hideInSetting: true },
  { prop: 'name', label: '岗位名称', minWidth: 120, showOverflowTooltip: true },
  { prop: 'postCode', label: '岗位编码', minWidth: 150, showOverflowTooltip: true },
  { prop: 'description', label: '岗位描述', minWidth: 150, showOverflowTooltip: true },
  { prop: 'status', label: '状态', minWidth: 90, slot: 'status' },
  { prop: 'action', label: '操作', minWidth: 200, fixed: 'right', slot: 'action', hideInSetting: true },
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

:deep(.el-dialog__header) {
  border-bottom: 1px solid rgba(0, 0, 0, 0.1);
  margin-bottom: 20px;
  padding-bottom: 16px;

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
