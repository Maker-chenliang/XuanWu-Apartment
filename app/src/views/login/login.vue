<!--
From Uiverse.io by micaelgomestavares - https://uiverse.io/micaelgomestavares/dull-walrus-66
MIT License, Copyright (c) JohnnyCSilva, JohnnyCSilva (João Silva), micaelgomestavares (Micael G. Tavares)
-->
<template>
  <main class="login-page" lang="zh-CN">
    <form class="form" novalidate @submit.prevent="submit">
      <header>
        <img :src="logo" alt="玄武" />
        <h1>玄武租房</h1>
        <p>找到喜欢的房子，住进向往的生活</p>
      </header>

      <h2 v-if="settingPassword">
        {{ registering ? "注册账号" : "找回密码" }}
      </h2>
      <label for="phone">手机号</label>
      <div class="field">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <rect x="5" y="2" width="14" height="20" rx="3" />
          <path d="M10 5h4m-3 14h2" />
        </svg>
        <input
          id="phone"
          v-model.trim="phone"
          type="tel"
          inputmode="numeric"
          maxlength="11"
          autocomplete="username"
          placeholder="请输入手机号"
          :disabled="busy"
        />
      </div>

      <template v-if="mode !== 'password'">
        <label for="code">短信验证码</label>
        <div class="field">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M12 2 3 6v5c0 5 4 9 9 11 5-2 9-6 9-11V6zM8 12l3 3 5-6" />
          </svg>
          <input
            id="code"
            v-model.trim="code"
            inputmode="numeric"
            autocomplete="one-time-code"
            maxlength="6"
            placeholder="请输入验证码"
          />
          <button
            class="link send"
            type="button"
            :disabled="busy || seconds > 0"
            @click="sendCode"
          >
            {{
              sending
                ? "发送中…"
                : seconds
                ? `${seconds} 秒后重发`
                : "获取验证码"
            }}
          </button>
        </div>
      </template>

      <template v-if="mode !== 'login'">
        <label for="password">{{
          settingPassword ? "设置新密码" : "密码"
        }}</label>
        <div class="field">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <rect x="4" y="10" width="16" height="12" rx="2" />
            <path d="M7 10V7a5 5 0 0 1 10 0v3" />
          </svg>
          <input
            id="password"
            v-model="password"
            minlength="8"
            maxlength="16"
            :type="visible ? 'text' : 'password'"
            :autocomplete="
              settingPassword ? 'new-password' : 'current-password'
            "
            :placeholder="
              settingPassword ? '请设置 8 至 16 位密码' : '请输入密码'
            "
          />
          <button
            class="eye"
            type="button"
            :aria-label="visible ? '隐藏密码' : '显示密码'"
            @click="visible = !visible"
          >
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M2 12Q12 -3 22 12Q12 27 2 12Z" />
              <circle cx="12" cy="12" r="3" fill="currentColor" />
              <path v-if="visible" d="M3 3l18 18" />
            </svg>
          </button>
        </div>
      </template>

      <button
        v-if="mode === 'password'"
        type="button"
        class="link forgot"
        :disabled="busy"
        @click="switchMode('reset')"
      >
        忘记密码？
      </button>
      <p v-if="mode === 'login'" class="hint">未注册的手机号验证后将自动注册</p>
      <button class="submit" type="submit" :disabled="busy">
        {{ submitting ? "处理中…" : submitText }}
      </button>
      <button
        v-if="settingPassword"
        type="button"
        class="link"
        :disabled="busy"
        @click="switchMode('password')"
      >
        返回登录
      </button>
      <template v-else>
        <p>
          还没有账号？
          <button
            type="button"
            class="link"
            :disabled="busy"
            @click="switchMode('register')"
          >
            立即注册
          </button>
        </p>
        <p class="divider">其他登录方式</p>
        <button
          class="alternative"
          type="button"
          :disabled="busy"
          @click="switchMode(mode === 'password' ? 'login' : 'password')"
        >
          <svg
            v-if="mode === 'password'"
            viewBox="0 0 24 24"
            aria-hidden="true"
          >
            <path
              d="M5 4h14q3 0 3 3v9q0 3-3 3h-9l-6 3v-3q-2 0-2-3V7q0-3 3-3Z"
            />
            <path d="M7 10h10M7 14h6" />
          </svg>
          {{ mode === "password" ? "手机号验证码登录" : "手机号密码登录" }}
        </button>
      </template>
    </form>
  </main>
</template>

<script setup lang="ts">
import { computed, onUnmounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { showToast } from "vant";
import logo from "@/assets/xuanwu.png";
import { getSmsCode, register, resetPassword } from "@/api/user";
import type { SmsPurpose } from "@/api/user/types";
import { useUserStore } from "@/store/modules/user";

type Mode = "password" | SmsPurpose;
const route = useRoute();
const router = useRouter();
const userStore = useUserStore();
const mode = ref<Mode>("password");
const phone = ref("");
const password = ref("");
const code = ref("");
const visible = ref(false);
const sending = ref(false);
const submitting = ref(false);
const busy = computed(() => sending.value || submitting.value);
const registering = computed(() => mode.value === "register");
const settingPassword = computed(
  () => registering.value || mode.value === "reset"
);
const submitText = computed(() =>
  registering.value ? "注册" : mode.value === "reset" ? "重置密码" : "登录"
);

function switchMode(next: Mode) {
  password.value = "";
  code.value = "";
  visible.value = false;
  mode.value = next;
}

function validPhone() {
  if (/^1[3-9]\d{9}$/.test(phone.value)) return true;
  showToast("请输入正确的手机号");
  return false;
}

const seconds = ref(0);
let timer: number | undefined;
onUnmounted(() => window.clearInterval(timer));

async function sendCode() {
  if (busy.value || seconds.value || mode.value === "password" || !validPhone())
    return;
  sending.value = true;
  try {
    await getSmsCode({ phone: phone.value, purpose: mode.value });
    showToast("验证码已发送");
    seconds.value = 60;
    timer = window.setInterval(() => {
      if (--seconds.value === 0) window.clearInterval(timer);
    }, 1000);
  } catch {
    return;
  } finally {
    sending.value = false;
  }
}

async function submit() {
  if (busy.value || !validPhone()) return;
  if (mode.value !== "password" && !/^\d{6}$/.test(code.value)) {
    return showToast("请输入六位短信验证码");
  }
  if (mode.value !== "login" && !password.value.trim()) {
    return showToast("请输入密码");
  }
  if (
    mode.value !== "login" &&
    (password.value.length < 8 || password.value.length > 16)
  ) {
    return showToast("密码长度应为 8 至 16 位");
  }
  submitting.value = true;
  try {
    if (settingPassword.value) {
      const save = registering.value ? register : resetPassword;
      await save({
        phone: phone.value,
        code: code.value,
        password: password.value
      });
      showToast(registering.value ? "注册成功，请登录" : "密码已重置，请登录");
      switchMode("password");
      return;
    }
    await userStore.LoginAction(
      mode.value === "password"
        ? { phone: phone.value, password: password.value }
        : { phone: phone.value, code: code.value }
    );
    const redirect = route.query.redirect;
    await router.replace(
      typeof redirect === "string" && redirect.startsWith("/") ? redirect : "/"
    );
  } catch {
    return;
  } finally {
    submitting.value = false;
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  min-height: 100dvh;
  display: grid;
  place-items: center;
  background: white;
  color: #151717;
  padding: 1.25rem 0.875rem;
  font: 0.875rem/1.5 -apple-system, BlinkMacSystemFont, "PingFang SC",
    "Microsoft YaHei", sans-serif;
}
.form {
  display: flex;
  flex-direction: column;
  gap: 0.625rem;
  width: min(100%, 28.125rem);
  min-width: 0;
  padding: 1.875rem clamp(1.125rem, 6vw, 1.875rem);
}
header,
p,
h2 {
  text-align: center;
}
header {
  margin-bottom: 0.875rem;
}
header img {
  width: 6rem;
  margin: 0 auto;
}
h1 {
  font-size: 1.625rem;
  font-weight: 700;
  letter-spacing: 0.08em;
  margin: 0.5rem 0 0.25rem;
}
header p,
.hint {
  color: #69717d;
  font-size: 0.8125rem;
}
h2,
label {
  font-size: 1rem;
  font-weight: 600;
}
.field + label {
  margin-top: 0.375rem;
}
.field,
.alternative {
  display: flex;
  align-items: center;
  gap: 0.625rem;
  border: 1.5px solid #ecedec;
  transition: border-color 0.2s ease-in-out;
}
.field,
.alternative,
.submit {
  width: 100%;
  height: 3.125rem;
  border-radius: 0.625rem;
}
.field {
  padding: 0 0.75rem;
}
.field:focus-within,
.alternative:hover {
  border-color: #2d79f3;
}
svg {
  width: 1.25rem;
  height: 1.25rem;
  flex: none;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.7;
  stroke-linejoin: round;
  stroke-linecap: round;
}
input {
  flex: 1;
  min-width: 0;
  height: 100%;
  font-size: 1rem;
  outline: none;
  background: transparent;
}
input::placeholder {
  font-size: 0.875rem;
}
input::-ms-reveal {
  display: none;
}
button {
  font-weight: 500;
  cursor: pointer;
}
button:disabled {
  opacity: 0.55;
  cursor: default;
}
.eye,
.send {
  height: 100%;
  padding-left: 0.25rem;
}
.link {
  color: #2d79f3;
}
.forgot {
  align-self: flex-end;
}
.submit {
  margin: 0.625rem 0;
  background: #151717;
  color: white;
  font-size: 0.9375rem;
}
.submit:hover {
  background: #252727;
}
.divider {
  display: flex;
  align-items: center;
  gap: 0.875rem;
  margin-top: 0.875rem;
  color: #69717d;
  font-size: 0.8125rem;
}
.divider::before,
.divider::after {
  content: "";
  flex: 1;
  border-top: 1px solid #ededef;
}
.alternative {
  justify-content: center;
  margin-top: 0.375rem;
  border-width: 1px;
}
</style>
