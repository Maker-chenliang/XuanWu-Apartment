<template>
  <div class="container">
    <div class="header">
      <button
        type="button"
        class="sidebar-toggle"
        aria-controls="admin-sidebar"
        :aria-expanded="!isCollapse"
        :aria-label="isCollapse ? '展开导航' : '收起导航'"
        @click="emit('toggle')"
      >
        <el-icon><Expand v-if="isCollapse" /><Fold v-else /></el-icon>
      </button>
      <div class="user-info">
        <el-dropdown trigger="click" @command="handleCommand">
          <span class="user-trigger">
            <el-avatar :size="40" :src="user.avatarUrl">
              <el-icon>
                <UserFilled />
              </el-icon>
            </el-avatar>
            <span>{{ user.name }}</span>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人信息</el-dropdown-item>
              <el-dropdown-item command="password">修改密码</el-dropdown-item>
              <el-dropdown-item command="logout">退出</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>
    <div class="tabs-row">
      <keep-alive>
        <el-tabs v-model="HeaderTabsActiveName" type="card" class="handleTabs" @tab-click="handlePathSwitch" closable
          @tab-remove="removeHeaderTabsList">
          <el-tab-pane v-for="(item, index) in HeaderTabsList" :key="index" :name="item.path">
            <template #label>
              <span class="tab-label">
                <el-icon v-if="tabIcons[item.path]">
                  <component :is="tabIcons[item.path]" />
                </el-icon>
                {{ item.topic }}
              </span>
            </template>
          </el-tab-pane>
        </el-tabs>
      </keep-alive>
    </div>

    <el-dialog v-model="profileVisible" title="个人信息" width="500" @closed="handleProfileClosed">
      <el-form ref="profileFormRef" :model="profileForm" :rules="profileRules" label-width="100px">
        <el-form-item label="头像" prop="avatarUrl">
          <el-upload v-model:file-list="profileAvatarList" :class="{ 'avatar-full': profileAvatarList.length > 0 }"
            list-type="picture-card" :auto-upload="false" :limit="1" :on-change="handleProfileAvatarChange"
            :on-remove="handleProfileAvatarRemove" :on-preview="handleProfileAvatarPreview">
            <el-icon class="avatar-upload-icon">
              <Plus />
            </el-icon>
          </el-upload>
          <el-dialog v-model="profilePreviewVisible" width="500" append-to-body>
            <img :src="profilePreviewUrl" class="avatar-preview-img" alt="头像预览" />
          </el-dialog>
        </el-form-item>
        <el-form-item label="用户名" prop="username">
          <el-input v-model="profileForm.username" placeholder="请填写用户名" clearable />
        </el-form-item>
        <el-form-item label="用户昵称" prop="name">
          <el-input v-model="profileForm.name" placeholder="请填写昵称" clearable />
        </el-form-item>
        <el-form-item label="手机" prop="phone">
          <el-input v-model="profileForm.phone" placeholder="请填写手机号" clearable />
        </el-form-item>
        <el-form-item label="岗位">
          <el-input :model-value="profileInfo.postName || ''" disabled placeholder="未分配岗位" />
        </el-form-item>
        <el-form-item label="用户身份">
          <el-tag :type="typeMeta.tag">{{ typeMeta.label }}</el-tag>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="profileSubmitting" @click="submitProfile">修改并保存</el-button>
          <el-button @click="profileVisible = false">取消</el-button>
        </div>
      </template>
    </el-dialog>

    <el-dialog v-model="passwordVisible" title="修改密码" width="460"
      :show-close="!passwordSubmitting" :close-on-click-modal="!passwordSubmitting"
      :close-on-press-escape="!passwordSubmitting" @closed="passwordFormRef?.resetFields()">
      <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules"
        label-width="100px" :disabled="passwordSubmitting" @submit.prevent="submitPassword">
        <el-form-item label="旧密码" prop="oldPassword">
          <el-input v-model="passwordForm.oldPassword" type="password" autocomplete="current-password"
            placeholder="请输入当前登录密码" show-password />
        </el-form-item>
        <el-form-item label="新密码" prop="password">
          <el-input v-model="passwordForm.password" type="password" autocomplete="new-password"
            placeholder="请输入新密码" show-password />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirmation">
          <el-input v-model="passwordForm.confirmation" type="password" autocomplete="new-password"
            placeholder="请再次输入新密码" show-password @keyup.enter="submitPassword" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" :loading="passwordSubmitting" @click="submitPassword">确认修改</el-button>
        <el-button :disabled="passwordSubmitting" @click="passwordVisible = false">取消</el-button>
      </template>
    </el-dialog>
  </div>
</template>
<script setup>
import {
  Expand,
  Fold,
  OfficeBuilding,
  Key,
  Operation,
  Clock,
  Document,
  User,
  Postcard,
  UserFilled,
  Plus,
} from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import { ref, reactive, onMounted, watch, computed } from 'vue';
import { ElMessage } from 'element-plus';
import { removeHeaderTabs, resetHeaderTabs, state, updateTabsActiveName } from '@/stores/state';
import { useUserStore } from '@/stores/user';
import { LOGIN_URL } from '@/config/config';
import { getMyInfo, isUsernameAvailable, updateMyInfo } from '@/api/system/staffManagement';
import { getUserInfo } from '@/api/login/adminLoginManagement';
import { uploadFile } from '@/api/apartment/apartment';
import GridIcon from '@/components/GridIcon.vue'

defineOptions({ name: 'AdminHeader' })

defineProps({
  isCollapse: {
    type: Boolean,
    default: false,
  },
})

const emit = defineEmits(['toggle'])

const router = useRouter()
const userStore = useUserStore()

const handleCommand = (command) => {
  if (command == 'logout') {
    resetHeaderTabs()
    userStore.logout()
    router.push(LOGIN_URL)
  }
  if (command == 'profile') {
    openProfile()
  }
  if (command === 'password') {
    passwordVisible.value = true
  }

}

const tabIcons = {
  '/index': GridIcon,
  '/apartmentManagement/apartmentManagement': OfficeBuilding,
  '/apartmentManagement/roomManagement': Key,
  '/apartmentManagement/attributeManagement/attributeManagement': Operation,
  '/leaseManagement/appointManagement': Clock,
  '/leaseManagement/agreementManagement': Document,
  '/customerManagement': User,
  '/system/postManagement': Postcard,
  '/system/staffsManagement': UserFilled,
}
const user = computed(() => userStore.userInfo)


const profileVisible = ref(false)
const profileSubmitting = ref(false)
const profileFormRef = ref()
const originalUsername = ref('')
const profileInfo = ref({})

const profileForm = reactive({
  username: '',
  name: '',
  phone: '',
  avatarUrl: '',
})

const profileAvatarList = ref([])
const profilePreviewVisible = ref(false)
const profilePreviewUrl = ref('')

// 用户类型：0 管理员 / 1 普通用户 / 3 超级管理员
const TYPE_META = {
  0: { label: '管理员', tag: 'success' },
  1: { label: '普通用户', tag: 'info' },
  3: { label: '超级管理员', tag: 'warning' },
}
const typeMeta = computed(() => TYPE_META[profileInfo.value.type] ?? { label: '—', tag: 'info' })

const usernameValidator = async (rule, value) => {
  if (!value) throw new Error('请填写用户名')
  if (value === originalUsername.value) return //没改就跳过校验,不调用查重接口
  const res = await isUsernameAvailable(value)
  if (!res.data) throw new Error('用户名已存在')
}

const passwordVisible = ref(false)
const passwordSubmitting = ref(false)
const passwordFormRef = ref()
const passwordForm = reactive({ oldPassword: '', password: '', confirmation: '' })
const passwordRules = {
  oldPassword: [{ required: true, whitespace: true, message: '请输入当前登录密码', trigger: 'blur' }],
  password: [{ required: true, whitespace: true, message: '请输入新密码', trigger: 'blur' }],
  confirmation: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_, value) => value === passwordForm.password || new Error('两次输入的新密码不一致'),
      trigger: 'blur',
    },
  ],
}

async function submitPassword() {
  if (passwordSubmitting.value) return
  passwordSubmitting.value = true
  try {
    await passwordFormRef.value.validate()
    const { oldPassword, password } = passwordForm
    await updateMyInfo({ oldPassword, password })
    ElMessage.success('密码修改成功')
    passwordVisible.value = false
  } catch {
    // 表单和请求拦截器分别显示校验与接口错误。
  } finally {
    passwordSubmitting.value = false
  }
}

const profileRules = {
  username: [
    { required: true, message: '请填写用户名', trigger: 'blur' },
    { validator: usernameValidator, trigger: 'blur' },
    {
      pattern: /^[A-Za-z0-9_]{3,15}$/,
      message: '用户名只能包含字母、数字、下划线，长度3-15位',
      trigger: 'blur',
    },
  ],
  name: [{ required: true, message: '请填写用户昵称', trigger: 'blur' }],
  phone: [
    { required: true, message: '请填写用户手机', trigger: 'blur' },
    {
      pattern: /^(?:1[3-9]\d{9}|0\d{2,3}-?\d{7,8})$/,
      message: '手机号或座机号格式不正确',
      trigger: 'blur',
    },
  ],
}

async function openProfile() {
  try {
    const res = await getMyInfo()
    const data = res.data ?? {}
    profileInfo.value = data

    profileForm.username = data.username ?? ''
    profileForm.name = data.name ?? ''
    profileForm.phone = data.phone ?? ''
    profileForm.avatarUrl = data.avatarUrl ?? ''
    originalUsername.value = data.username ?? ''


    profileAvatarList.value = data.avatarUrl ? [{ name: 'avatar', url: data.avatarUrl }] : []

    profileVisible.value = true
  } catch {
    // 拦截器已经弹过提示了
  }
}

function isImageFile(raw) {
  // 有些文件 type 为空，用扩展名兜底
  return raw.type
    ? raw.type.startsWith('image/')
    : /\.(png|jpe?g|gif|webp|bmp|svg)$/i.test(raw.name)
}

function handleProfileAvatarChange(uploadFile) {
  const raw = uploadFile.raw
  if (!raw) return

  if (!isImageFile(raw)) {
    ElMessage.error('请上传图片文件')
    profileAvatarList.value = profileAvatarList.value.filter(f => f.uid !== uploadFile.uid)
    return
  }
  if (raw.size / 1024 / 1024 > 10) {
    ElMessage.error('图片不能超过 10MB')
    profileAvatarList.value = profileAvatarList.value.filter(f => f.uid !== uploadFile.uid)
    return
  }

  // 头像只保留一张
  if (profileAvatarList.value.length > 1) {
    profileAvatarList.value = [uploadFile]
  }

  // 自动上传关闭时靠本地 blob 预览
  if (!uploadFile.url) {
    uploadFile.url = URL.createObjectURL(raw)
  }
}

function handleProfileAvatarRemove() {
  profileForm.avatarUrl = ''
}

function handleProfileAvatarPreview(file) {
  profilePreviewUrl.value = file.url
  profilePreviewVisible.value = true
}

function handleProfileClosed() {
  profileAvatarList.value = []
  profilePreviewVisible.value = false
  profileFormRef.value?.clearValidate()
}

async function submitProfile() {
  try {
    await profileFormRef.value.validate()
  } catch {
    return
  }
  profileSubmitting.value = true
  try {
    let avatarUrl = ''
    const avatarFile = profileAvatarList.value[0]
    if (avatarFile?.raw) {
      const res = await uploadFile(avatarFile.raw)
      avatarUrl = res.data
    } else if (avatarFile) {
      avatarUrl = avatarFile.url || profileForm.avatarUrl || ''
    }

    await updateMyInfo({
      username: profileForm.username,
      name: profileForm.name,
      phone: profileForm.phone,
      avatarUrl,
    })

    ElMessage.success('修改成功')
    profileVisible.value = false

    // 同步store
    try {
      const info = await getUserInfo()
      userStore.setUserInfo(info.data)
    } catch {
      // 拦截器已经弹过提示了
    }
  } catch {
    // 拦截器已经弹过提示了
  } finally {
    profileSubmitting.value = false
  }
}


const HeaderTabsActiveName = ref('')
const HeaderTabsList = computed(() => {
  const role = userStore.roleType
  return state.HeaderTabs.filter((tab) => {
    const roles = router.resolve(tab.path).meta.roles
    return !roles || roles.includes(role)
  })
})

onMounted(() => {
  HeaderTabsActiveName.value = state.TabsActiveName

})

watch(() => state.TabsActiveName, (val) => {
  HeaderTabsActiveName.value = val
})

const handlePathSwitch = (targetName) => {
  let name = targetName.props.name;
  updateTabsActiveName(name)
  HeaderTabsActiveName.value = name;
  // 手动跳转
  router.push({
    path: name
  })
}
// 删除tabs触发
const removeHeaderTabsList = (targetName) => {
  removeHeaderTabs(targetName)
  setTimeout(() => {
    // 利用定时器达到延时方法，防止HeaderTabsActiveName还未变就执行下面的跳转
    router.push({
      path: HeaderTabsActiveName.value
    })
  }, 0)
}

</script>
<style scoped>
.container {
  display: flex;
  flex-direction: column;
  height: 100%;
}

/* 上半：折叠按钮 + 用户信息 */
.header {
  height: 60%;
  display: flex;
  align-items: center;
}

.user-info {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 8px;
}

.user-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  font-size: larger;
}

/* 下半：标签页 */
.tabs-row {
  height: 40%;
  min-width: 0;
  display: flex;
  align-items: flex-end;
}

.handleTabs {
  width: 100%;
}



/* el-tabs__header 默认有 15px 下边距，留着会悬空，去掉才能贴底；
   卡片模式整条下边框也去掉 */
.handleTabs :deep(.el-tabs__header) {
  margin-bottom: 0;
  border-bottom: none;
}


.handleTabs :deep(.el-tabs__header .el-tabs__nav) {
  border: none;
}




.tab-label {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.sidebar-toggle {
  display: grid;
  width: 38px;
  height: 38px;
  place-items: center;
  color: var(--admin-muted);
  font-size: 18px;
  background: var(--admin-surface);
  border: 1px solid var(--admin-border);
  border-radius: 9px;
  cursor: pointer;
}

.sidebar-toggle:hover {
  color: var(--admin-accent);
  background: var(--admin-accent-soft);
}

:deep(.el-dialog__header) {
  border-bottom: 1px solid rgba(0, 0, 0, 0.1);
  margin-bottom: 20px;
  padding-bottom: 16px;
}

:deep(.el-upload--picture-card),
:deep(.el-upload-list--picture-card .el-upload-list__item) {
  width: 100px;
  height: 100px;
}

.avatar-upload-icon {
  font-size: 40px;
}

/* 已有头像时隐藏上传按钮，删掉后才重新出现（:limit="1" 满了也加不进去） */
.avatar-full :deep(.el-upload--picture-card) {
  display: none;
}

.avatar-preview-img {
  display: block;
  width: 100%;
}
</style>
