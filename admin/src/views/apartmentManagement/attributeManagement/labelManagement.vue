<template>
  <div class="header">
    标签信息管理
  </div>
  <div class="body" v-for="group in Tags" :key="group.type">
    <div class="label">{{ group.title }}</div>
    <span class="card">
      <div class="tag-row">
        <el-popover v-for="tag in group.tagList" :key="tag.id">
          <div class="item-actions">
            <el-button size="small" text type="primary" :icon="Edit" @click="openDialog(tag)">修改</el-button>
            <el-button size="small" text type="danger" :icon="Delete" @click="removeLabel(tag)">删除</el-button>
          </div>
          <template #reference>
            <el-tag :disable-transitions="false">
              {{ tag.name }}
            </el-tag>
          </template>
        </el-popover>

        <el-input v-if="inputVisibleType === group.type" :ref="el => (inputRef = el)" v-model="inputValue"
          class="tag-input" size="small" @keyup.enter="handleInputConfirm(group.type)"
          @blur="handleInputConfirm(group.type)" />
        <el-button v-else size="small" @click="showInput(group.type)">+ 添加新标签</el-button>
      </div>
    </span>
  </div>

  <el-dialog v-model="dialogVisible" :title="dialogTitle" @open="formRef?.clearValidate()">
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item label="标签名称" prop="name">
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
import { getLabelInfoList } from '@/api/apartment/apartment'
import { nextTick, ref, onMounted, reactive, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus';
import { Delete, Edit } from '@element-plus/icons-vue';
import { deleteLabelByIdInfo, saveOrUpdateLabelInfo, } from '@/api/apartment/attribute';
// ---- 标签弹窗 ----
const dialogVisible = ref(false)
const dialogType = ref(null)        //1 公寓 / 2 房间
const submitting = ref(false)
const formRef = ref()
const form = reactive({ name: '' })
const editingId = ref(null)
const rules = {
  name: [{ required: true, message: '请输入标签名称', trigger: 'blur' }],
}
const dialogTitle = computed(() => (dialogType.value === 1 ? '修改公寓标签' : '修改房间标签'))

function openDialog(tag) {
  dialogType.value = tag.type
  editingId.value = tag.id
  form.name = tag.name
  dialogVisible.value = true
}

async function submitLabel() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  submitting.value = true
  try {
    await saveOrUpdateLabelInfo({
      id: editingId.value,
      type: dialogType.value,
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
}

async function removeLabel(tag) {
  try {
    await ElMessageBox.confirm(`确定删除「${tag.name}」吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  try {
    await deleteLabelByIdInfo(tag.id)
    ElMessage.success('删除成功')
    loadDetail()
  } catch {
    // 拦截器已经弹过提示了
  }
}


const inputVisibleType = ref(null)
const inputValue = ref('')
let inputRef = null

function showInput(type) {
  inputVisibleType.value = type
  nextTick(() => inputRef?.input?.focus())
}

async function handleInputConfirm(type) {

  if (inputVisibleType.value !== type) return
  const name = inputValue.value.trim()
  inputVisibleType.value = null
  inputValue.value = ''
  if (!name) return
  try {
    await saveOrUpdateLabelInfo({ type, name })
    ElMessage.success('新增成功')
    loadDetail()
  } catch {
    // 拦截器已经弹过提示了
  }
}

// 列表。每项是「一组」：type 判类型、title 是标题、tagList 是这组下的标签。
const Tags = ref([])

async function loadDetail() {
  try {
    const [apartmentLabel, roomLabel] = await Promise.all([
      getLabelInfoList(1),
      getLabelInfoList(2),
    ])
    // 整体赋值，不要 push —— push 会让列表越滚越长
    Tags.value = [
      { type: 1, title: '公寓标签', tagList: apartmentLabel.data },
      { type: 2, title: '房间标签', tagList: roomLabel.data },
    ]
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
}

.label {
  flex: 0 0 80px;
  white-space: nowrap;
  padding-left: 14px;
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
