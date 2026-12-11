<template>
  <div class="header">
    房间基本信息管理
  </div>
  <div class="body" v-for="group in attrList" :key="group.id">

    <el-popover>
      <div class="item-actions">
        <el-button size="small" text type="primary" :icon="Edit" @click="openDialog(null, group)">修改</el-button>
        <el-button size="small" text type="danger" :icon="Delete"
          @click="removeAttrValueOrAttrKey(null, group)">删除</el-button>
      </div>
      <template #reference>
        <div class="label">{{ group.name }}</div>
      </template>
    </el-popover>
    <span class="card">
      <div class="tag-row">
        <el-popover v-for="attrValue in group.attrValueList" :key="attrValue.id">
          <div class="item-actions">
            <el-button size="small" text type="primary" :icon="Edit"
              @click="openDialog(attrValue, group)">修改</el-button>
            <el-button size="small" text type="danger" :icon="Delete"
              @click="removeAttrValueOrAttrKey(attrValue, group)">删除</el-button>
          </div>
          <template #reference>
            <el-tag :disable-transitions="false">
              {{ attrValue.name }}
            </el-tag>
          </template>
        </el-popover>
        <el-input v-if="inputVisibleId === group.id" :ref="el => (inputRef = el)" v-model="inputValue" class="tag-input"
          size="small" @keyup.enter="handleInputConfirm(group)" @blur="handleInputConfirm(group)" />
        <el-button v-else size="small" @click="showInput(group)">+ 添加新属性值</el-button>
      </div>
    </span>
  </div>
  <div class="actions">
    <el-button type="primary" @click="openAddAttrKey">添加新属性名称</el-button>
  </div>


  <el-dialog v-model="dialogVisible" :title="dialogTitle" @open="formRef?.clearValidate()">
    <!-- rules 是 computed，每次重算都是新对象。el-form 默认 validateOnRuleChange=true，
         会在 rules 变化时自动整表校验，导致一打开弹窗就弹红字，所以关掉 -->
    <el-form ref="formRef" :model="form" :rules="rules" :validate-on-rule-change="false" label-width="100px">
      <el-form-item :label="formName" prop="name">
        <el-input v-model="form.name" placeholder="请输入" clearable />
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
import { nextTick, ref, onMounted, reactive, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus';
import { Delete, Edit } from '@element-plus/icons-vue';
import { removeAttrKeyById, removeAttrValueById, saveOrUpdateAttrKey, saveOrUpdateAttrValue, } from '@/api/apartment/attribute';
import { getAttrInfoList } from '@/api/apartment/roomManagement';

// ---- 标签弹窗 ----
const dialogVisible = ref(false)
const dialogType = ref(null)
const submitting = ref(false)
const formRef = ref()
const form = reactive({ name: '' })
const editingId = ref(null)
const attrKeyId = ref(null)
const dialogTitle = computed(() => (dialogType.value !== null ? `修改${dialogType.value}属性` : '新增属性名称'))
const isKeyMode = ref(true)
const message = computed(() => (isKeyMode?.value ? '请输入属性名称' : '请输入属性值'))
const formName = computed(() => (isKeyMode.value ? '属性名称' : '属性值'))
// rules 必须是 computed。写成普通对象的话，message.value 只会在 setup 跑的那一瞬间读一次
const rules = computed(() => ({
  name: [{ required: true, message: message.value, trigger: 'blur' }],
}))
function openDialog(attrValue, group) {
  isKeyMode.value = attrValue == null
  dialogType.value = group?.name ?? null
  editingId.value = attrValue?.id ?? group?.id ?? null
  // 改属性名时第一个参数是 null，取属性前必须用 ?. ，否则 null.name 直接抛错
  if (attrValue?.name) {
    form.name = attrValue.name
  } else if (group?.name) {
    form.name = group.name
  }
  attrKeyId.value = attrValue?.attrKeyId ?? null
  dialogVisible.value = true
}

function openAddAttrKey() {
  isKeyMode.value = true
  dialogType.value = null
  editingId.value = null
  attrKeyId.value = null
  form.name = ''
  dialogVisible.value = true
}

async function submitLabel() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  submitting.value = true
  //修改属性值
  if (attrKeyId?.value) {
    try {
      await saveOrUpdateAttrValue({
        id: editingId.value,
        name: form.name,
        attrKeyId: attrKeyId.value
      })
      ElMessage.success('修改成功')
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
      await saveOrUpdateAttrKey({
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
      await saveOrUpdateAttrKey({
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

async function removeAttrValueOrAttrKey(attrValue, group) {
  // 删除属性值
  // 删属性名时第一个参数是 null，取属性前要用 ?. ，否则 null.name 直接抛错
  if (attrValue?.name) {
    try {
      await ElMessageBox.confirm(`确定删除「${attrValue.name}」吗？`, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      })
    } catch {
      return
    }
    try {
      await removeAttrValueById(attrValue.id)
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
      group.attrValueList.forEach(async (element) => {
        await removeAttrValueById(element.id)
      });
      await removeAttrKeyById(group.id)
      ElMessage.success('删除成功')
      loadDetail()
    } catch {
      // 拦截器已经弹过提示了
    }
  }

}



const inputVisibleId = ref(null)
const inputValue = ref('')
let inputRef = null

function showInput(group) {
  inputVisibleId.value = group.id
  nextTick(() => inputRef?.input?.focus())
}

async function handleInputConfirm(group) {

  if (inputVisibleId.value !== group.id) return
  const name = inputValue.value.trim()
  inputVisibleId.value = null
  inputValue.value = ''
  if (!name) return
  try {
    await saveOrUpdateAttrValue({
      name: name,
      attrKeyId: group.id
    })
    ElMessage.success('新增成功')
    loadDetail()
  } catch {
    // 拦截器已经弹过提示了
  }
}


const attrList = ref([])

async function loadDetail() {
  try {
    const getAttrList = await getAttrInfoList()
    attrList.value = getAttrList.data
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
  padding: 30px 20px 14px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.1);
  box-sizing: border-box;
  font-weight: bold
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
</style>
