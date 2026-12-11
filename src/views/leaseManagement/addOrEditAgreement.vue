<template>
  <div class="container">
    <div class="header">
      <span class="header-title">
        {{ id != null ? "编辑租约" : "新增租约" }}
      </span>
    </div>
    <el-skeleton :loading="pageLoading" animated>
      <template #template>
        <div class="body">
          <div v-for="i in 7" :key="i" class="skeleton-row">
            <el-skeleton-item variant="text" style="width: 90px; height: 18px" />
            <el-skeleton-item variant="rect" style="width: 320px; height: 32px; border-radius: 4px" />
          </div>
        </div>
        <div class="form-actions">
          <el-skeleton-item variant="rect" style="width: 150px; height: 32px; border-radius: 4px" />
          <el-skeleton-item variant="rect" style="width: 150px; height: 32px; margin-left: 12px; border-radius: 4px" />
        </div>
      </template>

      <el-form ref="formRef" class="body edit-form" :model="form" :rules="rules" label-width="auto" scroll-to-error>
        <el-form-item label="姓名" prop="name">
          <el-input v-model="form.name" placeholder="请输入姓名" clearable />
        </el-form-item>

        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="请输入手机号" clearable />
        </el-form-item>

        <el-form-item label="身份证号码" prop="identificationNumber">
          <el-input v-model="form.identificationNumber" placeholder="请输入身份证号码" clearable />
        </el-form-item>

        <el-form-item label="所属房间" prop="roomId">
          <div class="area-row">
            <el-select v-model="provinceId" placeholder="请选择省份" clearable
              @change="onProvinceChange(provinceId)">
              <el-option v-for="item in optionsProvince" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
            <el-select v-model="cityId" :disabled="provinceId != null ? false : true" placeholder="请选择城市"
              clearable @change="onCityChange(cityId)">
              <el-option v-for="item in optionsCity" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
            <el-select v-model="districtId" :disabled="cityId == null" placeholder="请选择地区"
              @change="onDistrictChange(districtId)" clearable>
              <el-option v-for="item in optionsArea" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
            <el-select v-model="form.apartmentId" :disabled="districtId == null" placeholder="请选择公寓"
              clearable @change="onApartmentChange(form.apartmentId)">
              <el-option v-for="item in optionsApartment" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
            <el-select v-model="form.roomId" :disabled="form.apartmentId == null" placeholder="请选择房间"
              clearable>
              <el-option v-for="item in optionsRoom" :key="item.id" :label="item.roomNumber" :value="item.id" />
            </el-select>
          </div>
        </el-form-item>

        <el-form-item label="开始时间" prop="leaseStartDate">
          <el-date-picker v-model="form.leaseStartDate" type="date" placeholder="开始时间" />
        </el-form-item>

        <el-form-item label="结束时间" prop="leaseEndDate">
          <el-date-picker v-model="form.leaseEndDate" type="date" placeholder="结束时间" />
        </el-form-item>

        <el-form-item label="支付方式" prop="paymentTypeId">
          <el-select v-model="form.paymentTypeId" placeholder="请选择支付方式">
            <el-option v-for="f in paymentTypeOptions" :key="f.id" :label="f.name" :value="f.id" />
          </el-select>
        </el-form-item>

        <el-form-item label="可选租期" prop="leaseTermId">
          <el-select v-model="form.leaseTermId" placeholder="请选择租期">
            <el-option v-for="f in leaseTermOptions" :key="f.id" :label="f.monthCount + f.unit" :value="f.id" />
          </el-select>
        </el-form-item>

        <el-form-item label="租金（元/月）" prop="rent">
          <el-input-number v-model="form.rent" :min="0" :step="1" />
        </el-form-item>

        <el-form-item label="押金（元）" prop="deposit">
          <el-input-number v-model="form.deposit" :min="0" :step="1" />
        </el-form-item>

        <el-form-item label="备注信息" prop="additionalInfo">
          <el-input v-model="form.additionalInfo" placeholder="请输入备注信息" type="textarea" clearable></el-input>
        </el-form-item>

      </el-form>
      <div class="form-actions">
        <el-button style="width: 150px;" type="primary" :loading="submitting" @click="submit">保存</el-button>
        <el-button style="width: 150px;" @click="goBack">取消</el-button>
      </div>
    </el-skeleton>
  </div>
</template>
<script setup>
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import { computed, onMounted, reactive, ref } from 'vue'
import { getCityList, getProvinceList, listDistrictInfoByCityId } from '@/api/apartment/apartment'
import { getApartmentListByDistrictId, getPaymentList, getRoomListByApartmentId, getTermList } from '@/api/apartment/roomManagement'
import { getAgreementById, saveOrUpdateAgreement } from '@/api/rentManagement/agreementManagement'
const router = useRouter()
const LIST_PATH = '/leaseManagement/agreementManagement'
const route = useRoute()

// 18 位身份证校验码（GB 11643-1999）
const ID_WEIGHTS = [7, 9, 10, 5, 8, 4, 2, 1, 6, 3, 7, 9, 10, 5, 8, 4, 2]
const ID_CHECK_CODES = ['1', '0', 'X', '9', '8', '7', '6', '5', '4', '3', '2']

function isValidIdCard(value) {
  if (!/^\d{15}$|^\d{17}[\dXx]$/.test(value)) return false
  // 15 位老身份证没有校验码，只校验位数和格式
  if (value.length === 15) return true
  let sum = 0
  for (let i = 0; i < 17; i++) sum += Number(value[i]) * ID_WEIGHTS[i]
  return ID_CHECK_CODES[sum % 11] === value[17].toUpperCase()
}

const rules = reactive({
  name: [
    { required: true, message: '请输入姓名' },
  ],
  phone: [
    { required: true, message: '请输入手机号' },
    {
      pattern: /^(?:1[3-9]\d{9}|0\d{2,3}-?\d{7,8})$/,
      message: '手机号或座机号格式不正确',

    },
  ],
  identificationNumber: [
    { required: true, message: '请输入身份证号码' },
    {
      validator: async (rule, value) => {
        // 空值交给上面的 required 处理
        if (!value) return
        if (!isValidIdCard(value)) throw new Error('身份证号码格式不正确')
      },

    },
  ],
  roomId: [
    { required: true, message: '请选择房间' },
  ],
  rent: [
    { required: true, message: '请完善租金信息' },
  ],
  paymentTypeId: [
    { required: true, message: '请选择支付方式' },
  ],
  leaseTermId: [
    { required: true, message: '请选择租期' },
  ],
  leaseStartDate: [
    { required: true, message: '请选择开始时间' },
  ],
  leaseEndDate: [
    { required: true, message: '请选择结束时间' },
  ]

})
const id = computed(() => route.params.id)
const form = reactive({
  id: null,
  phone: "",
  name: "",
  identificationNumber: "",
  apartmentId: null,
  roomId: null,
  leaseStartDate: "",
  leaseEndDate: "",
  leaseTermId: null,
  rent: 0,
  deposit: 0,
  paymentTypeId: null,
  status: 1,
  sourceType: 1,
  additionalInfo: ""
}
)

const formRef = ref()
const submitting = ref(false)

const pageLoading = ref(true)

async function submit() {
  try {
    await formRef.value.validate()
  } catch {
    ElMessage.warning('表单填写有误，请检查必填项')
    return
  }
  submitting.value = true
  try {
    await saveOrUpdateAgreement(form)
    ElMessage.success('保存成功')
    router.push(LIST_PATH)
  } catch {
    //同上
  }
  finally {
    submitting.value = false
  }
}
const goBack = (() =>
  router.push(LIST_PATH)
)

const optionsProvince = ref([])
const optionsCity = ref([])
const optionsArea = ref([])
const optionsApartment = ref([])
const optionsRoom = ref([])
const leaseTermOptions = ref([])
const paymentTypeOptions = ref([])
const provinceId = ref(null)
const cityId = ref(null)
const districtId = ref(null)

async function onProvinceChange(id) {
  cityId.value = null
  districtId.value = null
  form.apartmentId = null
  form.roomId = null
  optionsCity.value = []
  optionsArea.value = []
  optionsApartment.value = []
  if (!id) return
  try {
    optionsCity.value = (await getCityList(id)).data
  } catch {
    //同上
  }
}

async function onCityChange(id) {
  districtId.value = null
  form.apartmentId = null
  form.roomId = null
  optionsArea.value = []
  optionsApartment.value = []
  if (!id) return
  try {
    optionsArea.value = (await listDistrictInfoByCityId(id)).data
  } catch {
    //同上
  }
}

async function onDistrictChange(id) {
  form.apartmentId = null
  form.roomId = null
  optionsApartment.value = []
  if (!id) return
  try {
    optionsApartment.value = (await getApartmentListByDistrictId(id)).data
  } catch {
    //同上
  }
}

async function onApartmentChange(id) {
  form.roomId = null
  optionsRoom.value = []
  if (!id) return
  try {
    optionsRoom.value = (await getRoomListByApartmentId(id)).data
  } catch {
    //同上
  }
}


//获取数据
async function loadDetail() {
  try {
    const res = await getAgreementById(id.value)
    //只要LeaseAgreement的字段
    const { apartmentInfo, roomInfo, paymentType, leaseTerm, ...agreement } = res.data
    Object.assign(form, agreement)
    provinceId.value = apartmentInfo?.provinceId ?? null
    cityId.value = apartmentInfo?.cityId ?? null
    districtId.value = apartmentInfo?.districtId ?? null
    const [cityRes, areaRes, apartmentRes, roomRes] = await Promise.all([
      provinceId.value ? getCityList(provinceId.value) : null,
      cityId.value ? listDistrictInfoByCityId(cityId.value) : null,
      districtId.value ? getApartmentListByDistrictId(districtId.value) : null,
      form.apartmentId ? getRoomListByApartmentId(form.apartmentId) : null,
    ])

    if (cityRes) optionsCity.value = cityRes.data
    if (areaRes) optionsArea.value = areaRes.data
    if (apartmentRes) optionsApartment.value = apartmentRes.data
    if (roomRes) optionsRoom.value = roomRes.data
  } catch {
    // 拦截器已经弹过提示了
  }
}

//获取options信息
async function loadOptions() {
  try {
    const [province, paymentType, leaseTerm] = await Promise.all([
      getProvinceList(),
      getPaymentList(),
      getTermList()
    ])
    optionsProvince.value = province.data
    paymentTypeOptions.value = paymentType.data
    leaseTermOptions.value = leaseTerm.data


  } catch {
    // 同上
  }
}


onMounted(async () => {
  try {
    await loadOptions()
    if (id.value) {
      await loadDetail()
    }
  }
  catch {
    // 同上
  }
  finally {

    pageLoading.value = false
  }
}

)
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

.header {
  padding: 14px 20px 14px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.1);
  box-sizing: border-box;
  font-weight: bold
}

.body {
  padding: 20px;

  max-width: 720px;
}

/* 骨架行：左边标签、右边输入框，间距跟 el-form-item 的默认一致（22px） */
.skeleton-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 22px;
}

.preview-img {
  display: block;
  width: 100%;
}

.form-actions {
  display: flex;
  justify-content: center;
  width: 100%;
  padding-bottom: 15px;

}
</style>
