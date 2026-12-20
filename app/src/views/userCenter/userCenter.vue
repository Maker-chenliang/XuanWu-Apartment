<template>
  <main class="center">
    <header class="hero">
      <div class="topline">
        <h1>个人中心</h1>
        <button
          class="theme"
          :aria-label="useDarkMode() ? '切换浅色模式' : '切换深色模式'"
          @click="useToggleDarkMode"
        >
          <SvgIcon :name="useDarkMode() ? 'light' : 'dark'" size="20" />
        </button>
      </div>
      <div class="identity">
        <button
          class="portrait"
          aria-label="预览头像"
          @click="showImagePreview([avatar])"
        >
          <img :src="avatar" alt="个人头像" @error="avatar = defaultAvatar" />
        </button>
        <button class="name" @click="openProfile">
          <strong>{{ userStore.userInfo?.nickname || "租客" }}</strong>
          <span
            >编辑资料
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path
                d="m14 5 5 5M4 20l5-1L21 7a2 2 0 0 0 0-3l-1-1a2 2 0 0 0-3 0L5 15Z"
              />
            </svg>
          </span>
        </button>
      </div>
    </header>
    <nav aria-label="租房记录">
      <router-link to="/browsingHistory">
        <svg viewBox="0 0 32 32" aria-hidden="true">
          <path class="tint" d="M16 7a9 9 0 1 1-8 13L16 16Z" />
          <path d="M4 13a12 12 0 1 1 1 10M4 7v7h7m5-5v8l5 3" />
        </svg>
        浏览历史
      </router-link>
      <router-link to="/myAppointment">
        <svg viewBox="0 0 32 32" aria-hidden="true">
          <rect x="4" y="7" width="24" height="21" rx="4" />
          <path class="tint" d="M5 13h22v11q0 3-3 3H8q-3 0-3-3Z" />
          <path d="M10 4v6m12-6v6M4 14h24m-16 6 3 3 6-6" />
        </svg>
        我的预约
      </router-link>
      <router-link to="/myAgreement">
        <svg viewBox="0 0 32 32" aria-hidden="true">
          <path class="tint" d="M9 9h13v18H9z" />
          <path
            d="M25 12V7a3 3 0 0 0-3-3H9a3 3 0 0 0-3 3v18a3 3 0 0 0 3 3h13M11 10h8m-8 5h5m-5 6h3m4 2 1-4 7-7 3 3-7 7Z"
          />
        </svg>
        我的租约
      </router-link>
    </nav>
    <section class="account">
      <h2>账号安全</h2>
      <router-link :to="{ name: 'ChangePhone' }">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <rect x="5" y="2" width="14" height="20" rx="3" />
          <path d="M10 5h4m-3 14h2" />
        </svg>
        手机号
        <span>{{ userStore.userInfo?.phone }}</span>
        <van-icon name="arrow" />
      </router-link>
      <router-link :to="{ name: 'ChangePassword' }">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <rect x="4" y="10" width="16" height="12" rx="3" />
          <path d="M7 10V7a5 5 0 1 1 10 0v3m-5 5v2" />
        </svg>
        登录密码
        <span>修改密码</span>
        <van-icon name="arrow" />
      </router-link>
    </section>
    <button class="logout" @click="logout">退出登录</button>
    <van-popup
      v-model:show="show"
      round
      position="bottom"
      safe-area-inset-bottom
      :close-on-click-overlay="!busy"
      :close-on-popstate="!busy"
      :style="{ maxHeight: '95dvh' }"
      @closed="editing = false"
    >
      <div v-if="editing && userStore.userInfo" class="sheet">
        <div class="sheet-head">
          <h2>编辑资料</h2>
          <button aria-label="关闭" :disabled="busy" @click="show = false">
            <van-icon name="cross" />
          </button>
        </div>
        <ProfileEditor
          :user="userStore.userInfo"
          :avatar="avatar"
          @busy="busy = $event"
          @saved="saveProfile"
        />
      </div>
    </van-popup>
  </main>
</template>

<script setup lang="ts" name="UserCenter">
import { onActivated, onDeactivated, ref, watch } from "vue";
import { getAvatar } from "@/api/user";
import { showImagePreview, showToast } from "vant";
import { useRouter } from "vue-router";
import { useUserStore } from "@/store/modules/user";
import { useDarkMode, useToggleDarkMode } from "@/hooks/useToggleDarkMode";
import type { UserInfoInterface } from "@/api/user/types";
import defaultAvatar from "./tenant.svg";
import ProfileEditor from "./ProfileEditor.vue";

const router = useRouter();
const userStore = useUserStore();
const editing = ref(false);
const show = ref(false);
const busy = ref(false);
const avatar = ref(defaultAvatar);
const retry = ref(0);
watch(
  [() => userStore.userInfo?.avatarUrl, retry],
  async ([url], previous, onCleanup) => {
    avatar.value = defaultAvatar;
    if (!url) return;
    const match = url.match(/\/avatars\/\d+\/([a-f0-9-]{36})\.jpg$/i);
    if (!match) {
      avatar.value = url;
      return;
    }
    let active = true;
    let objectUrl: string | undefined;
    onCleanup(() => {
      active = false;
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    });
    try {
      const image = await getAvatar(match[1]);
      if (!active) return;
      if (image.type === "image/jpeg") {
        objectUrl = URL.createObjectURL(image);
        avatar.value = objectUrl;
      } else {
        avatar.value = url;
      }
    } catch {
      if (active) avatar.value = url;
    }
  },
  { immediate: true }
);

let firstVisit = true;
onActivated(() => {
  if (!firstVisit && avatar.value === defaultAvatar) retry.value++;
  firstVisit = false;
  userStore.GetInfoAction().catch(() => undefined);
});
onDeactivated(() => {
  show.value = false;
  editing.value = false;
});

async function openProfile() {
  if (!userStore.userInfo) {
    try {
      await userStore.GetInfoAction();
    } catch {
      return;
    }
  }
  editing.value = true;
  show.value = true;
}

function saveProfile(profile: UserInfoInterface) {
  userStore.setUserInfo(profile);
  show.value = false;
  showToast("资料已保存");
}

async function logout() {
  await userStore.Logout();
  await router.replace("/login");
}
</script>

<style scoped>
.center {
  --ink: #191919;
  --quiet: #777;
  --accent: #226b50;
  --rule: #edf0ed;
  --field: #f3f6f4;
  --sky: #e7f3eb;
  max-width: 34rem;
  margin: auto;
  background: var(--van-background-2);
  color: var(--ink);
  font-size: 1rem;
}
:global(.van-theme-dark .center) {
  --ink: #f5f5f5;
  --quiet: #abb6ae;
  --accent: #92d8b4;
  --rule: #343b37;
  --field: #29312d;
  --sky: #20372e;
}
.hero {
  position: relative;
  isolation: isolate;
  padding: calc(1rem + env(safe-area-inset-top)) 1.35rem 0;
  height: calc(clamp(14.6rem, 63vw, 19.5rem) + env(safe-area-inset-top));
  background: var(--sky);
}
.hero::before {
  content: "";
  position: absolute;
  z-index: -1;
  inset: 0;
  background: url("./neighborhood.svg") bottom center / 100% auto no-repeat;
}
:global(.van-theme-dark .hero::before) {
  filter: brightness(0.72);
}
.topline,
.identity,
.name span,
.account a,
.sheet-head {
  display: flex;
  align-items: center;
}
.topline,
.sheet-head {
  justify-content: space-between;
}
h1 {
  font-size: 1.25rem;
  font-weight: 650;
}
.theme,
.sheet-head button {
  display: grid;
  place-items: center;
  width: 2.5rem;
  height: 2.5rem;
  margin-right: -0.55rem;
}
.identity {
  gap: 1rem;
  margin-top: 1.35rem;
}
.portrait {
  border: 3px solid white;
  width: 4.75rem;
  height: 4.75rem;
  border-radius: 50%;
  overflow: hidden;
  flex: none;
}
.portrait img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.name {
  min-width: 0;
  text-align: left;
  max-width: 49%;
}
.name strong {
  display: block;
  font-size: 1.36rem;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.name span {
  gap: 0.35rem;
  color: var(--ink);
  font-size: 0.84rem;
  margin-top: 0.32rem;
}
svg {
  width: 1.3rem;
  height: 1.3rem;
  fill: none;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.75;
}
.name svg {
  width: 0.85rem;
  height: 0.85rem;
}
nav {
  display: flex;
  padding: 1.6rem 0.6rem 1.65rem;
}
nav a {
  flex: 1;
  display: grid;
  justify-items: center;
  gap: 0.55rem;
  font-size: 0.875rem;
}
nav svg {
  width: 1.85rem;
  height: 1.85rem;
  color: var(--accent);
  stroke-width: 1.9;
}
.tint {
  fill: currentColor;
  stroke: none;
  opacity: 0.13;
}
.account {
  padding: 0 1.4rem;
}
.account h2 {
  font-size: 1.05rem;
  font-weight: 650;
  margin-bottom: 0.4rem;
}
.account a {
  width: 100%;
  height: 3.75rem;
  gap: 0.65rem;
  font-size: 0.96rem;
  border-bottom: 1px solid var(--rule);
}
.account span {
  font-size: 0.87rem;
  color: var(--quiet);
  margin-left: auto;
  font-variant-numeric: tabular-nums;
}
.account .van-icon {
  color: var(--quiet);
  font-size: 0.87rem;
}
.logout {
  display: block;
  margin: 2.4rem auto 1rem;
  color: var(--quiet);
  font-size: 0.94rem;
  padding: 0.7rem 2rem;
}
button:active,
a:active {
  opacity: 0.65;
}
.sheet {
  padding: 1rem 1.4rem 1.75rem;
  max-width: 34rem;
  margin: auto;
}
.sheet-head {
  margin-bottom: 1rem;
}
.sheet-head h2 {
  font-size: 1.22rem;
  font-weight: 650;
}
.sheet-head button {
  font-size: 1.2rem;
  color: var(--quiet);
}
.sheet :deep(.field) {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  background: var(--field);
  border: 1px solid transparent;
  border-radius: 0.75rem;
  padding: 0 0.9rem;
  margin: 0.5rem 0 1rem;
}
.sheet :deep(.field:focus-within) {
  border-color: var(--accent);
}
.sheet :deep(input:not([type="range"])) {
  background: transparent;
  outline: none;
  min-width: 0;
  flex: 1;
  height: 3.1rem;
  font-size: 1rem;
  border: none;
}
.sheet :deep(label) {
  font-size: 0.9rem;
  font-weight: 500;
}
.sheet :deep(.action) {
  color: var(--ink);
  font-size: 0.87rem;
  font-weight: 500;
}
.sheet :deep(.save) {
  border-radius: 0.32rem;
  height: 2.875rem;
  font-size: 1rem;
  font-weight: 500;
  margin-top: 0.5rem;
}
.sheet :deep(button:disabled) {
  opacity: 0.5;
}
</style>
