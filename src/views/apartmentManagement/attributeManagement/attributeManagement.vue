<template>
  <div class="container">
    <FacilityManagement></FacilityManagement>
    <LabelManagement></LabelManagement>
    <RoomBaseManagement></RoomBaseManagement>
    <FeeManagement></FeeManagement>
    <TermManagement></TermManagement>
    <PaymentManagement></PaymentManagement>
  </div>
</template>
<script setup>
import FacilityManagement from './facilityManagement.vue';
import FeeManagement from './feeManagement.vue';
import LabelManagement from './labelManagement.vue';
import PaymentManagement from './paymentManagement.vue';
import RoomBaseManagement from './roomBaseManagement.vue';
import TermManagement from './termManagement.vue';


</script>
<style scoped>
.container {
  display: flex;
  flex-direction: column;
  background-color: var(--el-bg-color);
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  min-height: 0;
}
</style>
