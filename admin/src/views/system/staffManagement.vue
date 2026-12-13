<template>
  <div class="container">
    <div class="top">
      <span>
        员工姓名： <el-input v-model="searchName" placeholder="输入员工姓名" clearable style="width: 240px" />
      </span>
      <span>
        手机号码： <el-input v-model="searchPhone" placeholder="输入手机号码" clearable style="width: 240px" />
      </span>
    </div>

    <div class="top-next">
      <el-button type="primary" :icon="Search" @click="filter">搜索</el-button>
      <el-button :icon="Delete" @click="reset">重置</el-button>
    </div>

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
      <template #type="{ row }">
        <el-tag :type="row.type === 0 ? 'success' : 'info'">
          {{ row.type === 0 ? '管理员' : '普通用户' }}
        </el-tag>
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

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="500" @closed="handleDialogClosed">
      <el-form ref="formRef" :model="form" :rules="rules" :validate-on-rule-change="false" label-width="100px">
        <el-form-item label="头像" prop="avatarUrl">
          <el-upload v-model:file-list="avatarFileList" :class="{ 'avatar-full': avatarFileList.length > 0 }"
            list-type="picture-card" :auto-upload="false" :limit="1" :on-change="handleAvatarChange"
            :on-remove="handleAvatarRemove" :on-preview="handleAvatarPreview">
            <el-icon class="avatar-upload-icon">
              <Plus />
            </el-icon>
          </el-upload>
          <el-dialog v-model="avatarPreviewVisible" width="400" append-to-body>
            <img :src="avatarPreviewUrl" class="avatar-preview-img" alt="头像预览" />
          </el-dialog>
        </el-form-item>
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="请填写用户名" clearable />
        </el-form-item>
        <el-form-item label="用户密码" prop="password">
          <el-input v-model="form.password" type="password" show-password
            :placeholder="editingId == null ? '请填写用户密码' : '不修改请留空'" clearable />
        </el-form-item>
        <el-form-item label="用户昵称" prop="name">
          <el-input v-model="form.name" placeholder="请填写用户昵称" clearable />
        </el-form-item>
        <el-form-item label="手机" prop="phone">
          <el-input v-model="form.phone" placeholder="请填写用户手机" clearable />
        </el-form-item>
        <el-form-item label="岗位" prop="postId">
          <el-select v-model="form.postId" placeholder="请选择岗位" style="width: 100%">
            <el-option v-for="p in postOptions" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="用户类型" prop="type">
          <el-radio-group v-model="form.type">
            <el-radio :value="0">管理员</el-radio>
            <el-radio :value="1">普通用户</el-radio>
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
import { ref, watch, onMounted, reactive, computed } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Plus, Edit, Delete, Search, Setting, Refresh } from '@element-plus/icons-vue';
import CommonTable from '@/components/commonTable.vue';
import { listState } from '@/stores/listState';
import { getAllPostList } from '@/api/system/postManagement';
import { uploadFile } from '@/api/apartment/apartment';
import {
  getStaffList,
  saveOrUpdateStaff,
  isUsernameAvailable,
  updateStaffStatusById,
  deleteStaffById,
  getMyInfo,
} from '@/api/system/staffManagement';

const searchName = ref(null)
const searchPhone = ref(null)

const tableData = ref([])
const loading = ref(false)

const postOptions = ref([])

const dialogVisible = ref(false)
const dialogTitle = ref('新增用户')
const submitting = ref(false)
const formRef = ref()
const editingId = ref(null)
const originalUsername = ref('')

const form = reactive({
  username: '',
  password: '',
  name: '',
  phone: '',
  postId: null,
  type: null,
  status: 1,
  avatarUrl: '',
})


const avatarFileList = ref([])

const avatarPreviewVisible = ref(false)
const avatarPreviewUrl = ref('')

function handleAvatarPreview(uploadFile) {
  avatarPreviewUrl.value = uploadFile.url
  avatarPreviewVisible.value = true
}

function isImageFile(raw) {
  // 有些文件 type 为空，用扩展名兜底
  return raw.type
    ? raw.type.startsWith('image/')
    : /\.(png|jpe?g|gif|webp|bmp|svg)$/i.test(raw.name)
}

function handleAvatarChange(uploadFile) {
  const raw = uploadFile.raw
  if (!raw) return

  if (!isImageFile(raw)) {
    ElMessage.error('请上传图片文件')
    avatarFileList.value = avatarFileList.value.filter(f => f.uid !== uploadFile.uid)// 清除非图片文件
    return
  }
  if (raw.size / 1024 / 1024 > 10) {
    ElMessage.error('图片不能超过 10MB')
    avatarFileList.value = avatarFileList.value.filter(f => f.uid !== uploadFile.uid)
    return
  }

  // 头像只保留一张
  if (avatarFileList.value.length > 1) {
    avatarFileList.value = [uploadFile]
  }

  // 自动上传关闭时靠本地 blob 预览
  if (!uploadFile.url) {
    uploadFile.url = URL.createObjectURL(raw)
  }
}

function handleAvatarRemove() {
  form.avatarUrl = ''
}

// 弹窗一关闭就清掉头像列表
function resetAvatar() {
  avatarFileList.value = []
}


function handleDialogClosed() {
  form.password = ''
  resetAvatar()
  avatarPreviewVisible.value = false
  formRef.value?.clearValidate()
}

const usernameValidator = async (rule, value) => {
  if (!value) throw new Error('请填写用户名')
  if (editingId.value != null && value === originalUsername.value) return

  const res = await isUsernameAvailable(value)
  if (!res.data) throw new Error('用户名已存在')
}


const passwordValidator = (rule, value, callback) => {
  if (editingId.value == null && !value) callback(new Error('请填写用户密码'))
  else callback()
}




const rules = computed(() => ({
  username: [
    { required: true, message: '请填写用户名', trigger: 'blur' },
    { validator: usernameValidator, trigger: 'blur' },
    {
      pattern: /^[A-Za-z0-9_]{3,15}$/,
      message: '用户名只能包含字母、数字、下划线，长度3-15位',
      trigger: 'blur',
    },
  ],
  password: [
    { required: editingId.value == null, message: '请填写用户密码', trigger: 'blur' },
    { validator: passwordValidator, trigger: 'blur' },
  ],
  name: [{ required: true, message: '请填写用户昵称', trigger: 'blur' }],
  phone: [{ required: true, message: '请填写用户手机', trigger: 'blur' }, {
    pattern: /^(?:1[3-9]\d{9}|0\d{2,3}-?\d{7,8})$/,
    message: '手机号或座机号格式不正确',
    trigger: 'blur',
  },],
  postId: [{ required: true, message: '请选择岗位', trigger: 'blur' }],
  type: [{ required: true, message: '请选择用户类型', trigger: 'blur' }],

}))

const isFiltered = ref(false)

const filter = (() => {
  isFiltered.value = true
  if (currentPage.value !== 1) currentPage.value = 1
  else loadTableData()
})

const reset = (() => {
  searchName.value = null
  searchPhone.value = null
  isFiltered.value = false
  if (currentPage.value !== 1) currentPage.value = 1
  else loadTableData()
})

function openAdd() {
  editingId.value = null
  originalUsername.value = ''
  dialogTitle.value = '新增用户'
  form.username = ''
  form.password = ''
  form.name = ''
  form.phone = ''
  form.postId = null
  form.type = null
  form.status = 1
  form.avatarUrl = ''
  avatarFileList.value = []
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  originalUsername.value = row.username
  dialogTitle.value = '编辑用户信息'
  form.username = row.username
  form.password = ''
  form.name = row.name
  form.phone = row.phone
  form.postId = row.postId
  form.type = row.type
  form.status = row.status
  form.avatarUrl = row.avatarUrl ?? ''
  avatarFileList.value = row.avatarUrl
    ? [{ name: 'avatar', url: row.avatarUrl }]
    : []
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
    let oldPassword
    if (editingId.value != null && form.password) {
      const { data: currentUser } = await getMyInfo()
      if (String(currentUser.id) === String(editingId.value)) {
        const { value } = await promptCurrentPassword('请输入当前登录密码', '修改本人密码', '确认修改')
        oldPassword = value
      }
    }

    // 选了新头像才上传；没选就沿用原来的 URL
    // 以文件列表为准：
    // 列表为空 = 用户删掉了头像，发空串（发 null 会被 MyBatis-Plus 的 NOT_NULL 策略忽略）
    let avatarUrl = ''
    const avatarFile = avatarFileList.value[0]
    if (avatarFile?.raw) {  // 新加的raw:File{……}字段,浏览器上传的原始文件,新图
      const res = await uploadFile(avatarFile.raw)
      avatarUrl = res.data
    } else if (avatarFile) { // 有对象但没 File → 老头像 → 沿用 url
      avatarUrl = avatarFile.url || form.avatarUrl || ''
    }

    await saveOrUpdateStaff({
      id: editingId.value,
      username: form.username,
      password: form.password || null,
      oldPassword,
      name: form.name,
      phone: form.phone,
      postId: form.postId,
      type: form.type,
      status: form.status,
      avatarUrl,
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
    await updateStaffStatusById(row.id, val)
    row.status = val
    ElMessage.success(val === 1 ? '已启用' : '已停用')
  } catch {
    // 拦截器已经弹过提示了
  }
}

function promptCurrentPassword(message, title, confirmButtonText) {
  return ElMessageBox.prompt(message, title, {
    confirmButtonText,
    cancelButtonText: '取消',
    type: 'warning',
    inputType: 'password',
    inputValidator: (value) => Boolean(value?.trim()) || '请输入当前登录密码',
  })
}

async function remove(row) {
  try {
    const { value: password } = await promptCurrentPassword(
      `确定删除「${row.name}」员工账号吗？请输入当前登录密码。`,
      '删除后台账号',
      '确认删除',
    )
    await deleteStaffById(row.id, password)
    ElMessage.success('删除成功')
    loadTableData()
  } catch {
    // 拦截器已经弹过提示了
  }
}

async function loadTableData() {
  loading.value = true
  try {
    const res = await getStaffList({
      pageNum: currentPage.value,
      pageSize: pageSize.value,
      name: isFiltered.value ? searchName.value : undefined,
      phone: isFiltered.value ? searchPhone.value : undefined,
    })
    tableData.value = res.data.records
    total.value = res.data.total
  } catch {
    // 拦截器已经弹过提示了
  } finally {
    loading.value = false
  }
}

async function loadPostOptions() {
  try {
    const res = await getAllPostList()
    postOptions.value = res.data
  } catch {
    // 拦截器已经弹过提示了
  }
}

const total = ref(0)
const currentPage = ref(listState.staff.page)
const pageSize = ref(listState.staff.size)

watch([currentPage, pageSize], ([page, size]) => {
  listState.staff.page = page
  listState.staff.size = size
  loadTableData()
})

watch(() => listState.staff.page, (page) => {
  if (page !== currentPage.value) currentPage.value = page
})

const colums = reactive([
  { prop: 'index', label: '序号', width: 80, slot: 'index', hideInSetting: true },
  { prop: 'name', label: '员工姓名', minWidth: 120, showOverflowTooltip: true },
  { prop: 'phone', label: '手机号码', minWidth: 130 },
  { prop: 'postName', label: '岗位', minWidth: 120 },
  { prop: 'type', label: '用户类型', minWidth: 110, slot: 'type' },
  { prop: 'status', label: '状态', minWidth: 90, slot: 'status' },
  { prop: 'action', label: '操作', minWidth: 200, fixed: 'right', slot: 'action', hideInSetting: true },
])
colums.forEach(col => {
  col.visible = true
})

onMounted(() => {
  loadPostOptions()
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

/* 头像上传框缩小 */
:deep(.el-upload--picture-card),
:deep(.el-upload-list--picture-card .el-upload-list__item) {
  width: 100px;
  height: 100px;
}

.avatar-upload-icon {
  font-size: 20px;
}

/* 已有头像时隐藏上传按钮，删掉后才重新出现 */
.avatar-full :deep(.el-upload--picture-card) {
  display: none;
}

.avatar-preview-img {
  display: block;
  width: 100%;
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
