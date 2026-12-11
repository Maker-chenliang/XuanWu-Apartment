<template>
  <div class="header">
    租期管理
  </div>
  <div class="body">
    <div class="label">租期</div>
    <span class="card">
      <div class="tag-row">
        <el-popover v-for="group in termList" :key="group.id">
          <div class="item-actions">
            <el-button size="small" text type="primary" :icon="Edit" @click="openDialog(group)">修改</el-button>
            <el-button size="small" text type="danger" :icon="Delete" @click="removeTermValue(group)">删除</el-button>
          </div>
          <template #reference>
            <el-tag :disable-transitions="false">
              {{ group.monthCount + group.unit }}
            </el-tag>
          </template>
        </el-popover>
      </div>
      <span class="add" @click="openAddTermValue()">
        <el-icon :size="30">
          <Plus />
        </el-icon>
      </span>
    </span>
  </div>

  <el-dialog v-model="dialogVisible" :title="dialogTitle" @open="formRef?.clearValidate()">
    <el-form ref="formRef" :model="form" :rules="rules" :validate-on-rule-change="false" label-width="100px">
      <el-form-item label="租期月数" prop="monthCount">
        <el-input v-model="form.monthCount" placeholder="请输入租期时间（数字）" clearable />
      </el-form-item>
      <el-form-item label="单位" prop="unit">
        <el-input v-model="form.unit" placeholder="请输入单位（如：月）" clearable />
      </el-form-item>
    </el-form>
    <template #footer>
      <div class="dialog-footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitLabel">确定</el-button>
      </div>
    </template>
  </el-dialog>
</template>
<script setup>
import { ref, onMounted, reactive, computed } from 'vue'
import { ElMessage } from 'element-plus';
import { Delete, Edit, Plus } from '@element-plus/icons-vue';
import { deleteTermById, getTermList, saveOrUpdateTerm } from '@/api/apartment/roomManagement';
// ---- 标签弹窗 ----
const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref()
const form = reactive({ monthCount: '', unit: '' })
const editingId = ref(null)
const dialogTitle = computed(() => (editingId.value !== null ? '修改租期' : '新增租期'))
const rules = {
  monthCount: [{ required: true, message: '请填写租期时间', trigger: 'blur' }],
  unit: [{ required: true, message: '请填写单位', trigger: 'blur' }],
}

function openDialog(group) {
  editingId.value = group?.id ?? null
  // 改属性名时第一个参数是 null，取属性前必须用 ?. ，否则 null.name 直接抛错
  form.monthCount = group.monthCount
  form.unit = group.unit
  dialogVisible.value = true
}


function openAddTermValue() {
  editingId.value = null
  form.unit = ''
  form.monthCount = ''
  dialogVisible.value = true
}

async function submitLabel() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  submitting.value = true
  if (editingId?.value) {
    try {
      await saveOrUpdateTerm({
        id: editingId.value,
        monthCount: form.monthCount,
        unit: form.unit,
      })
      ElMessage.success('修改成功')
      dialogVisible.value = false
      loadDetail()
    } catch {
      // 拦截器已经弹过提示了
    } finally {
      submitting.value = false
    }
  } else {
    try {
      await saveOrUpdateTerm({
        monthCount: form.monthCount,
        unit: form.unit,
      })
      ElMessage.success('添加成功')
      dialogVisible.value = false
      loadDetail()
    } catch {
      // 拦截器已经弹过提示了
    } finally {
      submitting.value = false
    }
  }

}

async function removeTermValue(group) {
  try {
    await deleteTermById(group.id)
    ElMessage.success('删除成功')
    loadDetail()
  } catch {
    // 拦截器已经弹过提示了
  }

}

const termList = ref([])

async function loadDetail() {
  try {
    const res = await getTermList()
    termList.value = res.data
  } catch {
    //已处理
  }
}

onMounted(() => {
  loadDetail()
})
</script>
<style scoped>
.header {
  padding: 10px 20px 14px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.1);
  box-sizing: border-box;
  font-weight: bold;
}

.body {
  padding: 20px 10px 20px 10px;
  display: flex;
  align-items: center;
  gap: 20px;
  text-align: center;
}

.body.actions {
  padding-bottom: 20px;
}


.label {
  padding-left: 14px;
  flex: 0 0 80px;
  white-space: nowrap;
}

.card {
  display: flex;
  flex: 1;
  min-width: 0;
  align-items: center;
  gap: 24px;
  background-color: #e9eaed;
  border-radius: 20px;
  padding: 18px 28px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  flex-wrap: wrap;
}

.tag-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.tag-input {
  width: 80px;
  flex: none;
}

.item-actions {
  display: flex;
  justify-content: space-around;
  align-items: center;
}

.add {
  cursor: pointer;
  color: var(--el-text-color-regular);
}


.add:hover {
  color: var(--el-color-primary);
}
</style>
