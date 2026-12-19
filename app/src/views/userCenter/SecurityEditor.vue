<template>
  <main class="security" :class="{ night: useDarkMode() }">
    <header>
      <button
        type="button"
        aria-label="返回个人中心"
        :disabled="saving"
        @click="back"
      >
        <svg viewBox="0 0 24 24" width="24" height="24" aria-hidden="true">
          <path
            d="M16 3 7 12l9 9"
            fill="none"
            stroke="currentColor"
            stroke-width="1.7"
            stroke-linecap="round"
            stroke-linejoin="round"
          />
        </svg>
      </button>
    </header>
    <form @submit.prevent="save">
      <h1>{{ mode === "phone" ? "更换手机号" : "设置新密码" }}</h1>
      <div class="intro">
        <span v-if="userStore.userInfo?.phone"
          >当前绑定 {{ userStore.userInfo.phone }}</span
        >
        <button
          type="button"
          v-if="mode === 'password'"
          :disabled="busy"
          @click="toggleMethod"
        >
          {{ bySms ? "用原密码验证" : "用短信验证" }}
        </button>
      </div>

      <div v-if="mode === 'phone'" class="field">
        <label for="oldPhone">原手机号</label>
        <input
          id="oldPhone"
          v-model.trim="oldPhone"
          type="tel"
          inputmode="numeric"
          maxlength="11"
          autocomplete="off"
          placeholder="请输入原手机号"
          :disabled="busy"
          @input="oldCode = ''"
        />
      </div>
      <div class="field" v-if="mode === 'phone' || bySms">
        <label for="oldCode">{{
          mode === "phone" ? "原号验证码" : "验证码"
        }}</label>
        <input
          id="oldCode"
          v-model.trim="oldCode"
          placeholder="请输入验证码"
          inputmode="numeric"
          autocomplete="one-time-code"
          maxlength="6"
          :disabled="busy"
        />
        <button
          type="button"
          class="send"
          :disabled="
            busy || currentTimer > 0 || (mode === 'phone' && !oldPhoneValid)
          "
          @click="send(mode === 'phone' ? 'oldPhone' : 'password')"
        >
          {{ currentTimer ? currentTimer + " 秒后重发" : "获取验证码" }}
        </button>
      </div>
      <div v-else class="field">
        <label for="proof">原密码</label>
        <input
          id="proof"
          v-model="currentPassword"
          placeholder="请输入原密码"
          autocomplete="current-password"
          type="password"
          maxlength="16"
          :disabled="busy"
        />
      </div>

      <template v-if="mode === 'phone'">
        <div class="field">
          <label for="newPhone">新手机号</label>
          <input
            id="newPhone"
            v-model.trim="newPhone"
            type="tel"
            inputmode="numeric"
            maxlength="11"
            autocomplete="tel"
            placeholder="请输入新手机号"
            :disabled="busy"
            :aria-invalid="samePhone"
            :aria-describedby="samePhone ? 'phoneError' : undefined"
            @input="newCode = ''"
          />
        </div>
        <p v-if="samePhone" id="phoneError" role="alert">{{ samePhoneText }}</p>
        <div class="field">
          <label for="newCode">新号验证码</label>
          <input
            id="newCode"
            v-model.trim="newCode"
            inputmode="numeric"
            autocomplete="one-time-code"
            maxlength="6"
            placeholder="请输入验证码"
            :disabled="busy"
          />
          <button
            class="send"
            type="button"
            :disabled="busy || newTimer > 0"
            @click="send('newPhone')"
          >
            {{ newTimer ? newTimer + " 秒后重发" : "获取验证码" }}
          </button>
        </div>
      </template>
      <template v-else>
        <div class="field">
          <label for="newPassword">新密码</label>
          <input
            id="newPassword"
            v-model="newPassword"
            placeholder="请设置新密码"
            autocomplete="new-password"
            :type="visible ? 'text' : 'password'"
            maxlength="16"
            :disabled="busy"
          />
          <button
            type="button"
            class="eye"
            :aria-label="visible ? '隐藏密码' : '显示密码'"
            @click="visible = !visible"
          >
            <van-icon :name="visible ? 'closed-eye' : 'eye-o'" />
          </button>
        </div>
        <div class="field">
          <label for="confirmPassword">确认密码</label>
          <input
            id="confirmPassword"
            v-model="confirmation"
            placeholder="请再次输入新密码"
            autocomplete="new-password"
            :type="visible ? 'text' : 'password'"
            maxlength="16"
            :disabled="busy"
          />
        </div>
        <ul class="rules" aria-live="polite">
          <li :class="{ met: lengthValid }">
            <van-icon name="checked" aria-hidden="true" />
            密码长度为 8 至 16 位
          </li>
          <li :class="{ met: matches }">
            <van-icon name="checked" aria-hidden="true" />
            {{
              confirmation && !matches
                ? "两次输入的密码不一致"
                : "两次输入的密码一致"
            }}
          </li>
        </ul>
      </template>
      <van-button
        type="success"
        native-type="submit"
        block
        class="submit"
        :loading="saving"
        loading-text="保存中…"
        :disabled="busy"
      >
        {{ mode === "phone" ? "确认换绑" : "确定" }}
      </van-button>
      <p v-if="mode === 'password'">
        安全提示：修改密码后，所有设备都需要重新登录。
      </p>
    </form>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from "vue";
import { useRouter } from "vue-router";
import { showToast } from "vant";
import { changePassword, changePhone, sendProfileCode } from "@/api/user";
import type { ProfileCodePurpose } from "@/api/user/types";
import { useUserStore } from "@/store/modules/user";
import { useDarkMode } from "@/hooks/useToggleDarkMode";

const props = defineProps<{ mode: "phone" | "password" }>();
const userStore = useUserStore();
const router = useRouter();
const currentPassword = ref("");
const newPassword = ref("");
const confirmation = ref("");
const oldPhone = ref("");
const oldCode = ref("");
const newPhone = ref("");
const newCode = ref("");
const bySms = ref(false);
const visible = ref(false);
const saving = ref(false);
const sending = ref(false);
const busy = computed(() => saving.value || sending.value);
const phonePattern = /^1[3-9]\d{9}$/;
const oldPhoneValid = computed(() => phonePattern.test(oldPhone.value));
const samePhoneText = "原手机号跟更改手机号一致，请更换";
const samePhone = computed(
  () => oldPhoneValid.value && oldPhone.value === newPhone.value
);
const lengthValid = computed(
  () =>
    !!newPassword.value.trim() &&
    newPassword.value.length >= 8 &&
    newPassword.value.length <= 16
);
const matches = computed(
  () => !!confirmation.value && newPassword.value === confirmation.value
);

onMounted(() => {
  if (!userStore.userInfo?.phone)
    userStore.GetInfoAction().catch(() => undefined);
});

function back() {
  if (router.options.history.state.back === "/userCenter") router.back();
  else router.replace("/userCenter");
}

function toggleMethod() {
  bySms.value = !bySms.value;
  oldCode.value = "";
  currentPassword.value = "";
}

const currentTimer = ref(0);
const newTimer = ref(0);
let timer: number | undefined;
let disposed = false;
onUnmounted(() => {
  disposed = true;
  window.clearInterval(timer);
});

async function send(purpose: ProfileCodePurpose) {
  if (busy.value) return;
  if (purpose !== "password" && samePhone.value)
    return showToast(samePhoneText);
  const toNew = purpose === "newPhone";
  if (purpose === "oldPhone" && !oldPhoneValid.value)
    return showToast("请输入正确的原手机号");
  if (toNew && !phonePattern.test(newPhone.value))
    return showToast("请输入正确的新手机号");
  sending.value = true;
  try {
    const phone = toNew ? newPhone.value : oldPhone.value;
    await sendProfileCode(purpose, phone);
    if (disposed) return;
    if (toNew) newTimer.value = 60;
    else currentTimer.value = 60;
    showToast("验证码已发送");
    window.clearInterval(timer);
    timer = window.setInterval(() => {
      if (currentTimer.value) currentTimer.value--;
      if (newTimer.value) newTimer.value--;
      if (!currentTimer.value && !newTimer.value) window.clearInterval(timer);
    }, 1000);
  } catch {
    return;
  } finally {
    sending.value = false;
  }
}

async function save() {
  if (busy.value) return;
  const codePattern = /^\d{6}$/;
  if (props.mode === "phone") {
    if (!oldPhoneValid.value) return showToast("请输入正确的原手机号");
    if (samePhone.value) return showToast(samePhoneText);
    if (!phonePattern.test(newPhone.value))
      return showToast("请输入正确的新手机号");
    if (!codePattern.test(oldCode.value) || !codePattern.test(newCode.value))
      return showToast("请填写新旧手机号的六位验证码");
  } else {
    if (bySms.value && !codePattern.test(oldCode.value))
      return showToast("请输入六位短信验证码");
    if (!bySms.value && currentPassword.value.length < 8)
      return showToast("请输入原密码");
    if (!lengthValid.value) return showToast("新密码应为 8 至 16 位");
    if (!matches.value) return showToast("两次输入的新密码不一致");
    if (!bySms.value && currentPassword.value === newPassword.value)
      return showToast("新密码不能与原密码相同");
  }
  saving.value = true;
  try {
    if (props.mode === "phone") {
      await changePhone({
        oldPhone: oldPhone.value,
        newPhone: newPhone.value,
        oldCode: oldCode.value,
        newCode: newCode.value
      });
    } else {
      const proof = bySms.value
        ? { code: oldCode.value }
        : { currentPassword: currentPassword.value };
      await changePassword({ newPassword: newPassword.value, ...proof });
    }

    showToast(
      props.mode === "phone"
        ? "手机号已更换，请使用新号码登录"
        : "密码已更新，请重新登录"
    );
    await userStore.Logout();
    await router.replace({
      path: "/login",
      query: { redirect: "/userCenter" }
    });
  } catch {
    return;
  } finally {
    saving.value = false;
  }
}
</script>

<style scoped>
.security {
  --ink: #191919;
  --paper: #fff;
  --page: #efeff1;
  --quiet: #89898e;
  --placeholder: #c1c1c5;
  --line: #e5e5e5;
  --gutter: clamp(1.1rem, 6.6vw, 1.75rem);
  background: var(--page);
  min-height: 100vh;
  min-height: 100dvh;
  padding: env(safe-area-inset-top) 0 env(safe-area-inset-bottom);
  color: var(--ink);
  font-size: 1rem;
}
.security.night {
  --ink: #f5f5f5;
  --paper: #1c1c1e;
  --page: #111;
  --line: #38383b;
  --quiet: #aaaab0;
  --placeholder: #818186;
}
header,
form {
  max-width: 34rem;
  margin: auto;
}
header button {
  display: grid;
  place-items: center;
  width: 2.75rem;
  height: 3rem;
}
form {
  background: var(--paper);
  padding: 1.35rem var(--gutter) 1rem;
}
h1 {
  font-size: clamp(1.8rem, 8.5vw, 2.1rem);
  font-weight: 500;
  line-height: 1.35;
  letter-spacing: 0.02em;
}
.intro {
  display: flex;
  align-items: center;
  min-height: 2.75rem;
  margin: 0.5rem 0 0.45rem;
  font-size: 0.875rem;
  color: var(--quiet);
}
.intro button,
.field button {
  color: var(--ink);
  min-height: 2.75rem;
  font-size: 0.875rem;
  white-space: nowrap;
  margin-left: auto;
}
.field {
  display: flex;
  align-items: center;
  min-height: 3.5rem;
  border-bottom: 1px solid var(--line);
}
label {
  flex: none;
  width: 5.65rem;
}
input {
  min-width: 0;
  flex: 1;
  height: 3.3rem;
  outline: none;
  background: transparent;
  color: var(--ink);
  font-size: 1rem;
}
input::placeholder {
  color: var(--placeholder);
}
.send::before {
  content: "";
  display: inline-block;
  margin: 0 0.65rem 0 0.35rem;
  border-left: 1px solid var(--line);
  height: 1rem;
  vertical-align: middle;
}
.eye {
  width: 2.5rem;
  margin-right: -0.6rem;
}
.eye .van-icon {
  font-size: 1.2rem;
}
button:disabled:not(.submit) {
  color: var(--quiet);
}
.rules {
  display: grid;
  gap: 0.4rem;
  margin: 1.15rem 0 0;
  font-size: 0.87rem;
  color: var(--quiet);
}
.rules li {
  display: flex;
  align-items: center;
  gap: 0.45rem;
}
.rules .van-icon {
  font-size: 1.05rem;
  color: var(--placeholder);
}
.rules .met,
.rules .met .van-icon {
  color: var(--ink);
}
.submit {
  margin: 1.3rem -0.7rem 0;
  width: calc(100% + 1.4rem);
  height: 2.875rem;
  font-size: 1rem;
  font-weight: 500;
  border-radius: 0.32rem;
}
p {
  margin: 0.8rem -0.2rem 0;
  color: var(--quiet);
  font-size: 0.78rem;
  line-height: 1.6;
}
#phoneError {
  color: var(--van-danger-color);
  margin: 0.5rem 0 0;
}
@media (max-width: 22rem) {
  .intro,
  .intro button,
  .field button {
    font-size: 0.8rem;
  }
  label {
    font-size: 0.91rem;
    width: 5.05rem;
  }
  input::placeholder {
    font-size: 0.875rem;
  }
  .send::before {
    margin: 0 0.4rem 0 0.2rem;
  }
}
</style>
