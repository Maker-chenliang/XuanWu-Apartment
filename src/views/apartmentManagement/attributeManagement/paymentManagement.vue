<template>
  <div class="header">
    支付方式管理
  </div>
  <div class="body">
    <div class="label">支付方式</div>
    <span class="card">
      <div class="tag-row">
        <el-popover v-for="group in paymentList" :key="group.id">
          <div class="item-actions">
            <el-button size="small" text type="primary" :icon="Edit" @click="openDialog(group)">修改</el-button>
            <el-button size="small" text type="danger" :icon="Delete" @click="removePaymentValue(group)">删除</el-button>
          </div>
          <template #reference>
            <el-tag :disable-transitions="false">
              {{ group.name }}({{ group.additionalInfo }})
            </el-tag>
          </template>
        </el-popover>
      </div>
      <span class="add" @click="openAddPaymentValue()">
        <el-icon :size="30">
          <Plus />
        </el-icon>
      </span>
    </span>
  </div>

  <el-dialog v-model="dialogVisible" :title="dialogTitle" @open="formRef?.clearValidate()">
    <el-form ref="formRef" :model="form" :rules="rules" :validate-on-rule-change="false" label-width="auto">
      <el-form-item label="支付方式名称" prop="name">
        <el-input v-model="form.name" placeholder="请输入（如：月付）" clearable />
      </el-form-item>
      <el-form-item label="每次支付月数" prop="payMonthCount">
        <el-input-number v-model="form.payMonthCount" :min="1" :step="1" />
      </el-form-item>
      <el-form-item label="支付方式说明" prop="additionalInfo">
        <el-input v-model="form.additionalInfo" placeholder="请输入（如：押一付十）" clearable />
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
import { deletePaymentById, getPaymentList, saveOrUpdatePaymentType } from '@/api/apartment/roomManagement';

// ---- 标签弹窗 ----
const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref()
const form = reactive({ name: '', payMonthCount: 1, additionalInfo: '' })
const editingId = ref(null)
const dialogTitle = computed(() => (editingId.value !== null ? '修改支付方式' : '新增支付方式'))
const rules = {
  name: [{ required: true, message: '请填写支付方式名称', trigger: 'blur' }],
  additionalInfo: [{ required: true, message: '请填写支付方式说明', trigger: 'blur' }],
  payMonthCount: [{ required: true }],
}

function openDialog(group) {
  editingId.value = group?.id ?? null
  form.name = group.name
  form.payMonthCount = group.payMonthCount
  form.additionalInfo = group.additionalInfo
  dialogVisible.value = true
}


function openAddPaymentValue() {
  editingId.value = null
  form.name = ''
  form.payMonthCount = 1
  form.additionalInfo = ''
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
      await saveOrUpdatePaymentType({
        id: editingId.value,
        name: form.name,
        payMonthCount: form.payMonthCount,
        additionalInfo: form.additionalInfo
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
      await saveOrUpdatePaymentType({
        name: form.name,
        payMonthCount: form.payMonthCount,
        additionalInfo: form.additionalInfo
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

async function removePaymentValue(group) {
  try {
    await deletePaymentById(group.id)
    ElMessage.success('删除成功')
    loadDetail()
  } catch {
    // 拦截器已经弹过提示了
  }

}

const paymentList = ref([])

async function loadDetail() {
  try {
    const res = await getPaymentList()
    paymentList.value = res.data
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
