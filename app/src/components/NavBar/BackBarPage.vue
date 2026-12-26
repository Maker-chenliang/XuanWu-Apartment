<template>
  <div class="back-bar-page">
    <BackBar :fallback="fallback" />
    <main class="page-scroll">
      <slot />
    </main>
  </div>
</template>

<script setup lang="ts">
import BackBar from "./BackBar.vue";

defineProps<{ fallback?: string }>();
</script>

<style scoped>
.back-bar-page {
  display: grid;
  grid-template-rows: auto minmax(0, 1fr);
  grid-template-columns: minmax(0, 1fr);
  height: 100vh;
  height: 100dvh;
  overflow: hidden;
}

.page-scroll {
  overflow-x: hidden;
  overflow-y: auto;
  overscroll-behavior-y: contain;
  padding-bottom: env(safe-area-inset-bottom);
}
</style>
