<template>
  <div class="header">
    杂费信息管理
  </div>
  <div class="body" v-for="group in feeList" :key="group.id">
    <el-popover>
      <div class="item-actions">
        <el-button size="small" text type="primary" :icon="Edit" @click="openDialog(null, group)">修改</el-button>
        <el-button size="small" text type="danger" :icon="Delete"
          @click="removeFeeValueOrFeeKey(null, group)">删除</el-button>
      </div>
      <template #reference>
        <div class="label">{{ group.name }}</div>
      </template>
    </el-popover>
    <span class="card">
      <div class="tag-row">
        <el-popover v-for="feeValue in group.feeValueList" :key="feeValue.id">
          <div class="item-actions">
            <el-button size="small" text type="primary" :icon="Edit" @click="openDialog(feeValue, group)">修改</el-button>
            <el-button size="small" text type="danger" :icon="Delete"
              @click="removeFeeValueOrFeeKey(feeValue, group)">删除</el-button>
          </div>
          <template #reference>
            <el-tag :disable-transitions="false">
              {{ feeValue.name + feeValue.unit }}
            </el-tag>
          </template>
        </el-popover>
      </div>
      <span class="add" @click="openAddFeeValue(group)">
        <el-icon :size="30">
          <Plus />
        </el-icon>
      </span>
    </span>
  </div>
  <div class="actions">
    <el-button type="primary" @click="openAddFeeKey">添加新属性名称</el-button>
  </div>


  <el-dialog v-model="dialogVisible" :title="dialogTitle" @open="formRef?.clearValidate()">
    <el-form ref="formRef" :model="form" :rules="rules" :validate-on-rule-change="false" label-width="100px">
      <el-form-item :label="formName" prop="name">
        <el-input v-model="form.name" placeholder="请输入" clearable />
      </el-form-item>
      <el-form-item v-if="!isKeyMode" label="单位信息" prop="unit">
        <el-input v-model="form.unit" placeholder="请输入，例：元/月" clearable />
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
import { ElMessage, ElMessageBox } from 'element-plus';
import { Delete, Edit, Plus } from '@element-plus/icons-vue';
import { getFeeInfoList } from '@/api/apartment/apartment';
import { deleteFeeKeyById, deleteFeeValueById, saveOrUpdateFeeKey, saveOrUpdateFeeValue } from '@/api/apartment/attribute';


// ---- 标签弹窗 ----
const dialogVisible = ref(false)
const dialogType = ref(null)
const submitting = ref(false)
const formRef = ref()
const form = reactive({ name: '', unit: '' })
const editingId = ref(null)
const feeKeyId = ref(null)
const dialogTitle = computed(() => (dialogType.value !== null ? `修改${dialogType.value}属性` : (feeKeyId.value !== null ? `新增${addValueName.value}属性值` : '新增属性名称')))
const formName = computed(() => (isKeyMode.value ? '属性名称' : '属性值'))
const addValueName = ref(null)
const isKeyMode = ref(true)
const message = computed(() => (isKeyMode?.value ? '请输入属性名称' : '请输入属性值'))

// rules 必须是 computed。写成普通对象的话，message.value 只会在 setup 跑的那一瞬间读一次
const rules = computed(() => ({
  name: [{ required: true, message: message.value, trigger: 'blur' }],
  unit: [{ required: true, message: "请填写单位", trigger: 'blur' }]
}))
function openDialog(feeValue, group) {
  isKeyMode.value = feeValue == null
  dialogType.value = group?.name ?? null
  // 改的是「值」就要用 feeValue.id，改的是「名称」才用 group.id
  editingId.value = feeValue?.id ?? group?.id ?? null
  // 改属性名时第一个参数是 null，取属性前必须用 ?. ，否则 null.name 直接抛错
  if (feeValue?.name) {
    form.name = feeValue.name
    form.unit = feeValue.unit ?? ''
  } else if (group?.name) {
    form.name = group.name
    form.unit = ''
  }
  feeKeyId.value = feeValue?.feeKeyId ?? null
  dialogVisible.value = true
}


function openAddFeeValue(group) {
  isKeyMode.value = false
  dialogType.value = null
  editingId.value = null
  addValueName.value = group.name
  feeKeyId.value = group.id
  form.name = ''
  form.unit = ''
  dialogVisible.value = true
}


function openAddFeeKey() {
  isKeyMode.value = true
  dialogType.value = null
  editingId.value = null
  feeKeyId.value = null
  form.name = ''
  form.unit = ''
  dialogVisible.value = true
}

async function submitLabel() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  submitting.value = true
  //修改/添加属性值
  if (feeKeyId?.value) {
    try {
      await saveOrUpdateFeeValue({
        id: editingId?.value ?? null,
        name: form.name,
        unit: form.unit,
        feeKeyId: feeKeyId.value
      })
      ElMessage.success('操作成功')
      dialogVisible.value = false

      loadDetail()
    } catch {
      // 拦截器已经弹过提示了
    } finally {
      submitting.value = false
    }
  } else if (isKeyMode?.value) {
    //修改属性名称
    try {
      await saveOrUpdateFeeKey({
        id: editingId.value,
        name: form.name,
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
    //添加属性名称
    try {
      await saveOrUpdateFeeKey({
        name: form.name,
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

async function removeFeeValueOrFeeKey(feeValue, group) {
  //删除属性值
  // 删属性名时第一个参数是 null，取属性前要用 ?. ，否则 null.name 直接抛错
  if (feeValue?.name) {
    try {
      await ElMessageBox.confirm(`确定删除「${feeValue.name}」吗？`, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      })
    } catch {
      return
    }
    try {
      await deleteFeeValueById(feeValue.id)
      ElMessage.success('删除成功')
      loadDetail()
    } catch {
      // 拦截器已经弹过提示了
    }
  } else {
    //删除属性名称
    try {
      await ElMessageBox.confirm(`确定删除「${group.name}」吗？`, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      })
    } catch {
      return
    }
    try {
      group.feeValueList.forEach(async (element) => {
        await deleteFeeValueById(element.id)
      });
      await deleteFeeKeyById(group.id)
      ElMessage.success('删除成功')
      loadDetail()
    } catch {
      // 拦截器已经弹过提示了
    }
  }

}

const feeList = ref([])

async function loadDetail() {
  try {
    const getFeeList = await getFeeInfoList()
    feeList.value = getFeeList.data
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
  padding: 20px 10px 0 10px;
  display: flex;
  align-items: center;
  gap: 20px;
  text-align: center;
}

.actions {
  padding: 20px 20px 20px 20px;
  display: flex;
  align-items: center;
  gap: 20px;
  text-align: center;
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
