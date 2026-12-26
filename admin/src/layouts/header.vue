<template>
  <div class="header">
    <RouterLink :to="HOME_URL" class="header-brand" aria-label="玄武公寓首页" @click="emit('navigate', HOME_URL)">
      <img :src="logoUrl" width="42" height="32" alt="" />
      <span>玄武公寓</span>
    </RouterLink>

    <el-select
      class="menu-search"
      popper-class="admin-menu-search"
      model-value=""
      placeholder="搜索菜单"
      aria-label="搜索菜单"
      filterable
      default-first-option
      :show-arrow="false"
      :offset="8"
      @change="navigateToMenu"
    >
      <template #prefix>
        <el-icon><Search /></el-icon>
      </template>
      <el-option v-for="item in menuOptions" :key="item.path" :label="item.title" :value="item.path" />
    </el-select>

    <el-dropdown
      trigger="click"
      placement="bottom-end"
      popper-class="admin-account-menu"
      :show-arrow="false"
      @command="handleCommand"
    >
      <button class="user-trigger" type="button" aria-label="账号菜单">
        <el-avatar :size="30" :src="user.avatarUrl">
          <el-icon><UserFilled /></el-icon>
        </el-avatar>
        <span class="user-name">{{ user.name }}</span>
        <el-icon><ArrowDown /></el-icon>
      </button>
      <template #dropdown>
        <el-dropdown-menu>
          <el-dropdown-item command="profile" :icon="User">个人中心</el-dropdown-item>
          <el-dropdown-item command="password" :icon="Lock">修改密码</el-dropdown-item>
          <el-dropdown-item command="logout" :icon="SwitchButton">退出登录</el-dropdown-item>
        </el-dropdown-menu>
      </template>
    </el-dropdown>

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
import { ArrowDown, Lock, Plus, Search, SwitchButton, User, UserFilled } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import { ref, reactive, computed } from 'vue';
import { ElMessage } from 'element-plus';
import { resetHeaderTabs } from '@/stores/state';
import { useUserStore } from '@/stores/user';
import { HOME_URL, LOGIN_URL } from '@/config/config';
import { getMyInfo, isUsernameAvailable, updateMyInfo } from '@/api/system/staffManagement';
import { getUserInfo } from '@/api/login/adminLoginManagement';
import { uploadFile } from '@/api/apartment/apartment';
import logoUrl from '@/assets/icons/logo3.png'
import { menuIcons } from './menuIcons'

defineOptions({ name: 'AdminHeader' })

const emit = defineEmits(['navigate'])

const router = useRouter()
const userStore = useUserStore()

const menuOptions = computed(() => {
  const role = userStore.roleType
  return Object.keys(menuIcons).flatMap((path) => {
    const { title, roles } = router.resolve(path).meta
    return title && (!roles || roles.includes(role)) ? [{ path, title }] : []
  })
})

function navigateToMenu(path) {
  emit('navigate', path)
  router.push(path)
}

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


</script>
<style scoped>
.header {
  display: flex;
  height: 100%;
  align-items: center;
  gap: 14px;
  font-family: var(--nav-font);
  color: #191919;
}

.header-brand {
  display: inline-flex;
  flex: none;
  width: 232px;
  align-items: center;
  gap: 10px;
  font-size: 17px;
  font-weight: 600;
  color: inherit;
  text-decoration: none;
  white-space: nowrap;
}

.header-brand img {
  object-fit: contain;
}

.menu-search {
  width: clamp(160px, 16vw, 220px);
  min-width: 0;
  margin-right: auto;
  --el-color-primary: var(--nav-active);
}

.menu-search :deep(.el-select__wrapper) {
  padding: 0 10px;
  background: #f3f3f3;
  box-shadow: none;
}

.menu-search :deep(.el-select__prefix) {
  font-size: 16px;
}

.menu-search :deep(.el-select__wrapper.is-focused) {
  background: #fff;
  box-shadow: inset 0 0 0 1px var(--nav-active), 0 0 0 2px rgb(64 158 255 / 18%);
}

.menu-search :deep(.is-focused .el-icon) {
  color: var(--nav-active);
}

:global(.admin-menu-search.el-popper),
:global(.admin-account-menu.el-popper) {
  font-family: 'PingFang SC', 'Microsoft YaHei', Arial, sans-serif;
  border: 0;
  border-radius: 6px;
  box-shadow: 0 4px 14px rgb(0 0 0 / 16%);
}

:global(.admin-menu-search .el-select-dropdown__item),
:global(.admin-account-menu .el-dropdown-menu__item) {
  height: 30px;
  line-height: 30px;
  padding: 0 14px;
  font-size: 14px;
  color: #191919;
}

:global(.admin-account-menu .el-dropdown-menu) {
  min-width: 132px;
  padding: 5px 6px;
  --el-dropdown-menuItem-hover-fill: #f3f3f3;
  --el-dropdown-menuItem-hover-color: #191919;
}

:global(.admin-account-menu .el-dropdown-menu__item) {
  height: 28px;
  line-height: 28px;
  margin: 1px 0;
  padding: 0 8px;
  border-radius: 3px;
}

:global(.admin-account-menu .el-dropdown-menu__item .el-icon) {
  font-size: 16px;
  margin-right: 8px;
}

:global(.admin-menu-search .el-select-dropdown__item.is-hovering) {
  color: #409eff;
  background: #ecf5ff;
}

.user-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 5px 8px;
  border: 0;
  border-radius: 4px;
  background: transparent;
  color: #191919;
  font: 14px var(--nav-font);
  cursor: pointer;
}

.user-trigger:hover {
  background: #f3f3f3;
}

.user-name {
  max-width: min(32vw, 220px);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

@media (max-width: 720px) {
  .header-brand {
    width: auto;
  }

  .menu-search {
    flex: 1;
    max-width: 220px;
  }
}

@media (max-width: 540px) {
  .header {
    gap: 10px;
  }

  .user-name,
  .user-trigger > .el-icon {
    display: none;
  }

  .user-trigger {
    padding-inline: 0;
  }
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
