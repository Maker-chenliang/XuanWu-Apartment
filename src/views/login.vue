<template>
  <div class="login-page" :style="{ backgroundImage: `url(${loginBackground})` }">
    <div class="login-card"
      :style="{ transform: `scale(${cardScale})`, backgroundImage: `url(${loginCardBackground})` }">
      <div class="login-form">
        <el-image :src="logoUrl" style="width: 110px; height: 90px">
          <template #error>
            <el-icon>
              <Picture />
            </el-icon>
          </template>
        </el-image>
        <br>
        <h2 class="login-title">玄武公寓数据管理平台</h2>

        <el-form ref="formRef" :model="form" :rules="rules" @keyup.enter="submit">
          <el-form-item prop="username">
            <el-input v-model="form.username" placeholder="请输入用户名" size="large" :prefix-icon="User" clearable />
          </el-form-item>

          <el-form-item prop="password">
            <el-input v-model="form.password" type="password" placeholder="请输入密码" size="large" :prefix-icon="Lock"
              show-password clearable />
          </el-form-item>

          <el-form-item prop="captchaCode">
            <div class="captcha-row">
              <el-input v-model="form.captchaCode" placeholder="请输入验证码" size="large" :prefix-icon="Key" clearable />
              <img v-if="captchaImage" :src="captchaImage" class="captcha-img" alt="验证码" @click="loadCaptcha" />
            </div>
          </el-form-item>

          <el-button type="warning" size="large" class="login-btn" :loading="submitting" @click="submit">
            登录
          </el-button>
          <span class="login-bottom">忘记密码请向管理员重置密码</span>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElNotification } from 'element-plus'
import { User, Lock, Key, Picture } from '@element-plus/icons-vue'
import { getCaptcha, login, getUserInfo } from '@/api/login/adminLoginManagement'
import { useUserStore } from '@/stores/user'
import { HOME_URL } from '@/config/config'
import logoUrl from '@/assets/icons/logo3.png'
import loginBackground from '@/assets/fronts/loginBackground.jpeg'
import loginCardBackground from '@/assets/fronts/loginCardBackground.png'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formRef = ref()
const submitting = ref(false)
const captchaImage = ref('')

const form = reactive({
  username: '',
  password: '',
  captchaKey: '',
  captchaCode: '',
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'change' }],
  password: [{ required: true, message: '请输入密码', trigger: 'change' }],
  captchaCode: [{ required: true, message: '请输入验证码', trigger: 'change' }],
}

async function loadCaptcha() {
  try {
    const res = await getCaptcha()
    captchaImage.value = res.data.image
    form.captchaKey = res.data.key
    form.captchaCode = ''
  } catch {
    // 拦截器已提示
  }
}

async function submit() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  submitting.value = true
  try {
    const res = await login({
      username: form.username,
      password: form.password,
      captchaKey: form.captchaKey,
      captchaCode: form.captchaCode,
    })
    userStore.setToken(res.data)

    const info = await getUserInfo()
    userStore.setUserInfo(info.data)

    ElNotification({
      title: '登录成功',
      message: '今天你也要开心哦',
      type: 'success',
    })
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : HOME_URL
    router.replace(redirect)
  } catch {
    // 过期，失败刷新验证码
    loadCaptcha()
  } finally {
    submitting.value = false
  }
}

// 卡片设计尺寸，窗口更小时整体等比缩放，不压缩内部布局
const CARD_WIDTH = 1000
const CARD_HEIGHT = 625
const cardScale = ref(1)

function updateCardScale() {
  const sx = (window.innerWidth - 40) / CARD_WIDTH
  const sy = (window.innerHeight - 40) / CARD_HEIGHT
  cardScale.value = Math.min(1, sx, sy)
}

onMounted(() => {
  loadCaptcha()
  updateCardScale()
  window.addEventListener('resize', updateCardScale)
})

onUnmounted(() => {
  window.removeEventListener('resize', updateCardScale)
})




</script>

<style scoped>
.login-page {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100vh;
  overflow: hidden;
  background-color: #f2f3f5;

}

/* 固定设计尺寸，小窗口时由 JS 整体等比缩放，内部不压缩 */
.login-card {
  width: 1000px;
  height: 625px;
  flex-shrink: 0;
  transform-origin: center center;
  background-color: #fff;

  background-size: cover;
  background-position: center;
  background-repeat: no-repeat;
  border-radius: 14px;
  box-shadow: 0 16px 40px rgba(0, 0, 0, 0.15);
  display: flex;
  align-items: center;
  justify-content: flex-end;
  padding-right: 5%;
  box-sizing: border-box;

}

.login-form {
  width: 340px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.login-title {
  margin: 0 0 28px;
  text-align: center;
  font-size: 22px;
  color: rgb(82, 73, 73);
  font-weight: 530;
}

.login-bottom {
  display: flex;
  justify-content: flex-end;
  font-size: 12px;
  font-weight: 530;
  margin-top: 5px;
  color: rgb(208, 145, 63);
}

.captcha-row {
  display: flex;
  gap: 10px;
  width: 100%;
}

.captcha-img {
  width: 130px;
  height: 40px;
  flex-shrink: 0;
  cursor: pointer;
  border-radius: 4px;
}

.login-btn {
  width: 100%;
  margin-top: 8px;
}
</style>
