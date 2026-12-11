<script setup></script>

<template>
  <router-view />
</template>

<style>
/* 全局重置——前后台通用 */
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

/* html {
  overflow-y: scroll;
} */
body {
  margin: 0;
}

/* ===== 手机端适配 ===== */

/* 列表页筛选区：控件不再用行内的固定 240px。
   侧边栏收起后主区只有三百来像素，标签 + 240px 的下拉放不下，会横向顶出卡片。
   让每个筛选项独占一行，控件吃掉标签剩下的宽度并允许收缩 */
@media (max-width: 720px) {
  .top>span {
    width: 100%;
    min-width: 0;
  }

  .top>span .el-select,
  .top>span .el-input {
    /* 行内 style 的优先级比选择器高，必须 !important 才盖得住 */
    width: auto !important;
    flex: 1 1 0;
    min-width: 0;
  }
}

/* 弹窗：width 属性是写在内联 style 上的 CSS 变量 --el-dialog-width，
   内联优先级更高，同样要 !important；
   :not(.is-fullscreen) 是为了不破坏 fullscreen 弹窗的 100% 宽度 */
@media (max-width: 640px) {
  .el-dialog:not(.is-fullscreen) {
    --el-dialog-width: 92vw !important;
  }
}

/* ===== 编辑页（公寓 / 房间 / 租约） ===== */

/* 省/市/区这排级联下拉：放不下就换行。
   之前每个下拉写死 240px 又不换行，三个就 736px，手机屏直接横向溢出 */
.area-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  width: 100%;
}

/* 每个下拉平分这一行；200px 是下限，容器更窄时自动换到下一行。
   min-width: 0 是关键：flex 子项默认 min-width:auto，不允许缩到内容以下 */
.area-row .el-select {
  flex: 1 1 200px;
  min-width: 0;
}

/* 手机端：标签换到输入框上方，避免左侧标签被挤成「省/份」一列。
   这里用 .edit-form 而不是 .body —— .body 在配套/杂费/标签管理等页面也在用 */
@media (max-width: 640px) {
  .edit-form .el-form-item {
    display: block;
  }

  .edit-form .el-form-item__label {
    /* label-width="auto" 会在标签上写行内 width，必须 !important 才盖得住 */
    width: auto !important;
    height: auto;
    line-height: 22px;
    margin-bottom: 4px;
    padding-right: 0;
    justify-content: flex-start;
  }
}
</style>
