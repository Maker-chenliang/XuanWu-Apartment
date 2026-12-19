<template>
  <form @submit.prevent="save">
    <div class="photo">
      <button
        v-show="!source"
        type="button"
        class="preview"
        aria-label="更换头像"
        :disabled="busy"
        @click="chooser?.click()"
      >
        <img :src="avatar" alt="当前头像" />
        <span><van-icon name="photograph" /></span>
      </button>
      <canvas
        v-show="source"
        ref="canvas"
        width="512"
        height="512"
        aria-label="拖动调整头像位置"
        @pointerdown="startDrag"
        @pointermove="drag"
        @lostpointercapture="dragging = false"
      />
      <input
        ref="chooser"
        hidden
        type="file"
        accept="image/jpeg,image/png,image/webp"
        @change="choose"
      />
      <template v-if="source">
        <input
          type="range"
          aria-label="缩放头像"
          min="1"
          max="3"
          step="0.01"
          v-model.number="zoom"
          @input="redraw"
          :disabled="busy"
        />
        <p>拖动图片调整位置</p>
      </template>
      <button
        type="button"
        class="action"
        :disabled="busy"
        @click="chooser?.click()"
      >
        {{ source ? "重新选择" : "更换头像" }}
      </button>
    </div>
    <label for="nickname">昵称</label>
    <div class="field">
      <input
        id="nickname"
        v-model="nickname"
        placeholder="请输入昵称"
        autocomplete="nickname"
        :disabled="busy"
      />
      <span :class="{ invalid: length > 20 }">{{ length }} / 20</span>
    </div>
    <van-button
      class="save"
      type="success"
      native-type="submit"
      block
      :disabled="busy || (!source && nickname.trim() === user.nickname)"
    >
      {{ busy ? "处理中…" : "保存" }}
    </van-button>
  </form>
</template>

<script setup lang="ts">
import { computed, ref, shallowRef, watch } from "vue";
import { showToast } from "vant";
import { saveProfile } from "@/api/user";
import type { UserInfoInterface } from "@/api/user/types";

const props = defineProps<{ user: UserInfoInterface; avatar: string }>();
const emit = defineEmits<{
  (event: "saved", profile: UserInfoInterface): void;
  (event: "busy", state: boolean): void;
}>();
const nickname = ref(props.user.nickname || "");
const length = computed(() => Array.from(nickname.value.trim()).length);
const chooser = ref<HTMLInputElement>();
const canvas = ref<HTMLCanvasElement>();
const source = shallowRef<HTMLImageElement>();
const zoom = ref(1);
const busy = ref(false);
watch(busy, state => emit("busy", state), { flush: "sync" });
let offsetX = 0,
  offsetY = 0,
  previousX = 0,
  previousY = 0;
let dragging = false;

async function choose(event: Event) {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];
  input.value = "";
  if (!file || busy.value) return;
  if (!["image/jpeg", "image/png", "image/webp"].includes(file.type))
    return showToast("请选择 JPG、PNG 或 WebP 图片");
  if (file.size > 10 * 1024 * 1024) return showToast("请选择 10 MB 以内的图片");
  const url = URL.createObjectURL(file);
  busy.value = true;
  try {
    const image = new Image();
    image.src = url;
    await image.decode();
    source.value = image;
    zoom.value = 1;
    offsetX = offsetY = 0;
    redraw();
  } catch {
    showToast("无法读取这张图片，请换一张");
  } finally {
    URL.revokeObjectURL(url);
    busy.value = false;
  }
}

function redraw() {
  const image = source.value;
  const context = canvas.value?.getContext("2d");
  if (!image || !context) return;
  const size = context.canvas.width;
  const scale =
    (size * zoom.value) / Math.min(image.naturalWidth, image.naturalHeight);
  const width = image.naturalWidth * scale;
  const height = image.naturalHeight * scale;
  const limitX = (width - size) / 2;
  const limitY = (height - size) / 2;
  offsetX = Math.max(-limitX, Math.min(offsetX, limitX));
  offsetY = Math.max(-limitY, Math.min(offsetY, limitY));
  context.fillStyle = "#fff";
  context.fillRect(0, 0, size, size);
  context.drawImage(image, offsetX - limitX, offsetY - limitY, width, height);
}

function startDrag(event: PointerEvent) {
  if (busy.value || !event.isPrimary) return;
  canvas.value?.setPointerCapture(event.pointerId);
  previousX = event.clientX;
  previousY = event.clientY;
  dragging = true;
}

function drag(event: PointerEvent) {
  if (!dragging || !event.isPrimary || !canvas.value) return;
  const ratio = canvas.value.width / canvas.value.clientWidth;
  offsetX += (event.clientX - previousX) * ratio;
  offsetY += (event.clientY - previousY) * ratio;
  previousX = event.clientX;
  previousY = event.clientY;
  redraw();
}

async function save() {
  if (busy.value) return;
  if (!length.value || length.value > 20)
    return showToast("昵称应为 1 至 20 个字符");
  busy.value = true;
  try {
    let image: Blob | null = null;
    if (source.value && canvas.value) {
      const target = canvas.value;
      image = await new Promise<Blob | null>(resolve =>
        target.toBlob(resolve, "image/jpeg", 0.9)
      );
      if (!image) return showToast("图片处理失败，请重新选择");
    }
    const { data } = await saveProfile(
      nickname.value.trim(),
      image || undefined
    );
    emit("saved", data);
  } catch {
    return;
  } finally {
    busy.value = false;
  }
}
</script>

<style scoped>
.photo {
  display: grid;
  justify-items: center;
  gap: 0.45rem;
  margin-bottom: 1rem;
}
.preview {
  position: relative;
}
.preview img,
canvas {
  width: 6.4rem;
  height: 6.4rem;
  object-fit: cover;
  border-radius: 50%;
}
.preview span {
  display: grid;
  place-items: center;
  position: absolute;
  right: 0;
  bottom: 0.12rem;
  width: 2rem;
  height: 2rem;
  border-radius: 50%;
  background: var(--van-success-color);
  color: white;
  border: 2px solid var(--van-background-2);
}
canvas {
  width: 10rem;
  height: 10rem;
  touch-action: none;
  cursor: grab;
}
input[type="range"] {
  width: 10rem;
  accent-color: var(--accent);
  margin-top: 0.4rem;
}
.field span,
.photo p {
  color: var(--quiet);
  font-size: 0.8rem;
}
.field .invalid {
  color: var(--van-danger-color);
}
</style>
