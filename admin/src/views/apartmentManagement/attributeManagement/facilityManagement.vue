<template>
  <div class="header">
    配套信息管理
  </div>
  <div class="body">
    <span class="label">公寓配套</span>
    <span class="card">
      <el-popover v-for="item in apartmentFacility" :key="item.id" placement="bottom" :width="150">
        <div class="item-actions">
          <el-button size="small" text type="primary" :icon="Edit" @click="openDialog(1, item)">修改</el-button>
          <el-button size="small" text type="danger" :icon="Delete" @click="removeFacility(item)">删除</el-button>
        </div>
        <template #reference>
          <span class="facility-item">
            <img v-if="iconMap[item.icon]" class="icon" :src="iconMap[item.icon]" :alt="item.name" />
            <span>{{ item.name }}</span>
          </span>
        </template>
      </el-popover>
      <span class="add" @click="openDialog(1)">
        <el-icon :size="30">
          <Plus />
        </el-icon>
      </span>
    </span>
  </div>
  <div class="body">
    <span class="label">房间配套</span>
    <span class="card">
      <el-popover v-for="item in roomFacility" :key="item.id" placement="bottom" :width="150">
        <div class="item-actions">
          <el-button size="small" text type="primary" :icon="Edit" @click="openDialog(2, item)">修改</el-button>
          <el-button size="small" text type="danger" :icon="Delete" @click="removeFacility(item)">删除</el-button>
        </div>
        <template #reference>
          <span class="facility-item">
            <img v-if="iconMap[item.icon]" class="icon" :src="iconMap[item.icon]" :alt="item.name" />
            <span>{{ item.name }}</span>
          </span>
        </template>
      </el-popover>
      <span class="add" @click="openDialog(2)">
        <el-icon :size="30">
          <Plus />
        </el-icon>
      </span>
    </span>
  </div>
  <el-dialog v-model="dialogVisible" :title="dialogTitle" @open="formRef?.clearValidate()">
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item label="配套名称" prop="name">
        <el-input v-model="form.name" placeholder="请输入" clearable />
      </el-form-item>
      <el-form-item label="配套图标" prop="icon">
        <el-select v-model="form.icon" placeholder="请选择配套图标" clearable style=" width: 80%;">
          <!-- iconMap 是 { 图标名: url }，所以 v-for 的 (值, 键) 顺序是 (url, name) -->
          <el-option v-for="(url, name) in iconMap" :key="name" :label="name" :value="name">
            <img :src="url" class="option-icon" />
            <span>{{ name }}</span>
          </el-option>
        </el-select>
        <!-- 选完在右边回显一下选中的图标 -->
        <img v-if="form.icon" :src="iconMap[form.icon]" class="preview-icon" />
      </el-form-item>
    </el-form>
    <template #footer>
      <div class="dialog-footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitFacility">确定</el-button>
      </div>
    </template>
  </el-dialog>
</template>
<script setup>
import { getFacilityInfoList } from '@/api/apartment/apartment';
import { removeFacilityInfoById, saveOrUpdateFacilityInfo } from '@/api/apartment/attribute';
import { Delete, Edit, Plus } from '@element-plus/icons-vue';
import { computed, onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
// Vite 打包时是静态分析的，import('.../rent/' + name + '.svg') 这种拼出来的路径它认不出来。
// import.meta.glob 在构建时把整个目录扫一遍，返回 { 文件路径: 模块 } 的对象。
// eager: true  → 直接拿到结果，不用 await
// import: 'default' → 取模块的 default 导出（SVG 的 default 就是它的 URL）
const iconModules = import.meta.glob('@/assets/icons/rent/*.svg', { eager: true, import: 'default' })

// key 是 "./24H安保.svg" 这种，拆出文件名去掉后缀当键，拼成 { 图标名: url }
const iconMap = Object.fromEntries(
  Object.entries(iconModules).map(([path, url]) => [
    path.split('/').pop().replace('.svg', ''),
    url,
  ])
)
// ---- 配套弹窗 ----
const dialogVisible = ref(false)
const dialogType = ref(1)           // 1 = 公寓配套，2 = 房间配套
const submitting = ref(false)
const formRef = ref()
const form = reactive({ name: '', icon: '' })
const rules = {
  name: [{ required: true, message: '请输入配套名称', trigger: 'blur' }],
  // el-select 不触发 blur，触发时机要写 change
  icon: [{ required: true, message: '请选择配套图标', trigger: 'blur' }],
}


const editingId = ref(null)

const dialogTitle = computed(() => {
  const what = dialogType.value === 1 ? '公寓配套' : '房间配套'
  return (editingId.value == null ? '新增' : '修改') + what
})


function openDialog(type, item = null) {
  dialogType.value = type
  editingId.value = item?.id ?? null
  form.name = item?.name ?? ''
  form.icon = item?.icon ?? ''
  dialogVisible.value = true
}

async function submitFacility() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  submitting.value = true
  try {
    await saveOrUpdateFacilityInfo({
      id: editingId.value,
      type: dialogType.value,
      name: form.name,
      icon: form.icon,
    })
    ElMessage.success(editingId.value == null ? '新增成功' : '修改成功')
    dialogVisible.value = false
    loadDetail()
  } catch {
    // 拦截器已经弹过提示了
  } finally {
    submitting.value = false
  }
}



async function removeFacility(item) {
  try {
    await ElMessageBox.confirm(`确定删除「${item.name}」吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  try {
    await removeFacilityInfoById(item.id)
    ElMessage.success('删除成功')
    loadDetail()
  } catch {
    // 拦截器已经弹过提示了
  }
}

const roomFacility = ref([])
const apartmentFacility = ref([])
async function loadDetail() {
  try {
    const [roomFacilities, apartmentFacilities] = await Promise.all([
      getFacilityInfoList(2),
      getFacilityInfoList(1)
    ])
    roomFacility.value = roomFacilities.data
    apartmentFacility.value = apartmentFacilities.data
  } catch {
    //同上
  }
}


onMounted(() => {
  loadDetail()
})
</script>
<style scoped>
.header {
  padding: 14px 20px 14px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.1);
  box-sizing: border-box;
  font-weight: bold
}

.body {
  padding: 20px 10px 0 10px;
  display: flex;
  align-items: center;
  gap: 20px;
}


.label {
  flex: 0 0 80px;
  white-space: nowrap;
  padding-left: 14px;
}

/* 用 flex:1 吃掉剩余空间，而不是 width:100%（那是父容器全宽，算上内外边距必溢出） */
.card {
  display: flex;
  flex: 1;
  min-width: 0;
  align-items: center;
  gap: 24px;
  background-color: #e9eaed;
  border-radius: 20px;
  padding: 18px 28px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  flex-wrap: wrap;
}

/* 每一项竖向排：图标在上，文字在下。>span 只命中 v-for 出来的那一层，
   不会影响到里面的文字 span */
.card>span {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  line-height: 1;
  color: var(--el-text-color-regular);
  white-space: nowrap;
}

.icon {
  width: 28px;
  height: 28px;
}


.add {
  cursor: pointer;
}

.add:hover {
  color: var(--el-color-primary);
}

/* 下拉选项里的小图标。el-option 的内容是行内排的，
   所以用 vertical-align 对齐，不能上 flex */
.option-icon {
  width: 18px;
  height: 18px;
  vertical-align: middle;
  margin-right: 8px;
}



.facility-item {
  cursor: pointer;
}

/* 气泡里的「修改 / 删除」两个按钮并排 */
.item-actions {
  display: flex;
  justify-content: space-around;
  align-items: center;
}

.preview-icon {
  width: 30px;
  height: 30px;
  margin-left: 12px;
  flex-shrink: 0;
}
</style>
