<template>
  <header class="back-bar" :class="{ floating }">
    <button
      type="button"
      :aria-label="fallback ? '返回上一页' : '返回个人中心'"
      :disabled="disabled"
      @click="back"
    >
      <svg viewBox="0 0 24 24" width="24" height="24" aria-hidden="true">
        <path
          d="M16 3 7 12l9 9"
          fill="none"
          stroke="currentColor"
          :stroke-width="floating ? 2.5 : 1.7"
          stroke-linecap="round"
          stroke-linejoin="round"
        />
      </svg>
    </button>
  </header>
</template>

<script setup lang="ts">
import { useRouter } from "vue-router";

const props = defineProps<{
  floating?: boolean;
  disabled?: boolean;
  fallback?: string;
}>();
const router = useRouter();

function back() {
  const previous = router.options.history.state.back;
  if (props.fallback) {
    if (previous) router.back();
    else router.replace(props.fallback);
  } else if (previous === "/userCenter") {
    router.back();
  } else {
    router.replace("/userCenter");
  }
}
</script>

<style scoped>
.back-bar {
  padding-top: env(safe-area-inset-top);
  background: #efeff1;
  color: #191919;
}
:global(.van-theme-dark .back-bar) {
  background: #111;
  color: #f5f5f5;
}
.back-bar button {
  display: grid;
  place-items: center;
  width: 2.75rem;
  height: 3rem;
  margin-left: max(0rem, (100% - 34rem) / 2);
}
.back-bar.floating {
  position: fixed;
  z-index: 100;
  top: calc(0.875rem + env(safe-area-inset-top));
  left: calc(0.875rem + env(safe-area-inset-left));
  padding: 0;
  color: #fff;
  background: transparent;
}
.floating button {
  width: 2.5rem;
  height: 2.5rem;
  margin: 0;
  background: rgb(0 0 0 / 45%);
  border-radius: 0.5rem;
}
.floating button:active {
  background: rgb(0 0 0 / 60%);
}
</style>
