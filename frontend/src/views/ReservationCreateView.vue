<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchLabSchedule } from '@/api/lab'
import { createReservation, fetchReservationOptions } from '@/api/reservation'
import PageHeader from '@/components/PageHeader.vue'

const route = useRoute()
const router = useRouter()
const formRef = ref()
const loading = ref(false)
const loadingOptions = ref(true)
const scheduleLoading = ref(false)
const options = ref(null)
const schedule = ref(null)

const form = reactive({
  labId: route.query.labId ? Number(route.query.labId) : null,
  reservationDate: typeof route.query.date === 'string' ? route.query.date : '',
  startTime: typeof route.query.start === 'string' ? route.query.start : '',
  endTime: typeof route.query.end === 'string' ? route.query.end : '',
  title: '',
  purpose: '',
  participantCount: 1,
  remark: '',
})

const rules = {
  labId: [{ required: true, message: '请选择实验室', trigger: 'change' }],
  reservationDate: [{ required: true, message: '请选择预约日期', trigger: 'change' }],
  startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  endTime: [{ required: true, message: '请选择结束时间', trigger: 'change' }],
  title: [
    { required: true, message: '请输入实验名称', trigger: 'blur' },
    { max: 100, message: '实验名称不能超过 100 字', trigger: 'blur' },
  ],
  purpose: [
    { required: true, message: '请填写实验用途 / 实验内容', trigger: 'blur' },
    { max: 500, message: '实验用途不能超过 500 字', trigger: 'blur' },
  ],
  participantCount: [{ required: true, message: '请填写参与人数', trigger: 'change' }],
  remark: [{ max: 255, message: '备注不能超过 255 字', trigger: 'blur' }],
}

const labs = computed(() => options.value?.labs || [])
const selectedLab = computed(
  () => labs.value.find((lab) => lab.id === form.labId) || null,
)
const minDate = computed(() => options.value?.dateRange?.minDate || '')
const maxDate = computed(() => options.value?.dateRange?.maxDate || '')
const timeStart = computed(() => selectedLab.value?.openStart || '08:00')
const timeEnd = computed(() => selectedLab.value?.openEnd || '22:00')

function parseDateOnly(value) {
  return new Date(`${value}T00:00:00`)
}

function disabledDate(current) {
  if (!minDate.value || !maxDate.value) {
    return false
  }
  const day = new Date(current.getFullYear(), current.getMonth(), current.getDate())
  return day < parseDateOnly(minDate.value) || day > parseDateOnly(maxDate.value)
}

async function loadSchedule() {
  if (!form.labId || !form.reservationDate) {
    schedule.value = null
    return
  }
  scheduleLoading.value = true
  try {
    schedule.value = await fetchLabSchedule(form.labId, form.reservationDate)
  } catch (error) {
    ElMessage.error(error?.message || '时段加载失败')
  } finally {
    scheduleLoading.value = false
  }
}

async function loadOptions() {
  loadingOptions.value = true
  try {
    options.value = await fetchReservationOptions()
    if (!form.labId && labs.value.length > 0) {
      form.labId = labs.value[0].id
    }
    if (!form.reservationDate && minDate.value) {
      form.reservationDate = minDate.value
    }
    await loadSchedule()
  } catch (error) {
    ElMessage.error(error?.message || '预约选项加载失败')
  } finally {
    loadingOptions.value = false
  }
}

function chooseSlot(slot) {
  if (slot.occupied || slot.ended) {
    return
  }
  form.startTime = slot.start
  form.endTime = slot.end
}

async function submit() {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  if (form.startTime >= form.endTime) {
    ElMessage.warning('结束时间必须晚于开始时间')
    return
  }

  loading.value = true
  try {
    const result = await createReservation({
      labId: form.labId,
      reservationDate: form.reservationDate,
      startTime: form.startTime,
      endTime: form.endTime,
      title: form.title.trim(),
      purpose: form.purpose.trim(),
      participantCount: form.participantCount,
      remark: form.remark.trim(),
    })
    if (result?.status === 'APPROVED') {
      ElMessage.success('预约已通过自动审批，请按时使用实验室')
    } else {
      ElMessage.success('预约已提交，请等待教师审核')
    }
    router.push({ name: 'my-reservations' })
  } catch (error) {
    ElMessage.error(error?.message || '预约提交失败')
  } finally {
    loading.value = false
  }
}

watch(
  () => [form.labId, form.reservationDate],
  () => {
    loadSchedule()
  },
)

onMounted(loadOptions)
</script>

<template>
  <div>
    <PageHeader
      eyebrow="RESERVATION"
      title="提交预约"
      description="填写实验信息并选择空闲时段，提交后由教师审核。"
    >
      <template #actions>
        <el-button @click="router.back()">返回</el-button>
      </template>
    </PageHeader>

    <div v-loading="loadingOptions" class="detail-layout">
      <div class="content-card">
        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-width="118px"
          label-position="right"
        >
          <el-form-item label="实验室" prop="labId">
            <el-select v-model="form.labId" placeholder="请选择实验室" style="width: 100%">
              <el-option
                v-for="lab in labs"
                :key="lab.id"
                :label="`${lab.name}（${lab.code}）`"
                :value="lab.id"
              />
            </el-select>
          </el-form-item>

          <el-form-item label="预约日期" prop="reservationDate">
            <el-date-picker
              v-model="form.reservationDate"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="请选择预约日期"
              :disabled-date="disabledDate"
              :clearable="false"
              style="width: 100%"
            />
            <div v-if="selectedLab" class="muted-text" style="margin-top: 6px">
              开放时间 {{ selectedLab.openStart }} - {{ selectedLab.openEnd }}，容量 {{ selectedLab.capacity }} 人
            </div>
          </el-form-item>

          <el-form-item label="空闲时段">
            <div v-loading="scheduleLoading" class="slot-grid" style="min-height: 32px">
              <el-button
                v-for="slot in schedule?.slots || []"
                :key="`${slot.start}-${slot.end}`"
                size="small"
                class="slot-button"
                :class="{ 'is-occupied': slot.occupied || slot.ended }"
                :disabled="slot.occupied || slot.ended"
                @click="chooseSlot(slot)"
              >
                {{ slot.start }} - {{ slot.end }}
              </el-button>
              <span v-if="!schedule?.slots?.length" class="muted-text">选择实验室和日期后查看时段。</span>
            </div>
          </el-form-item>

          <el-form-item label="开始时间" prop="startTime">
            <el-time-select
              v-model="form.startTime"
              :start="timeStart"
              :end="timeEnd"
              step="00:30"
              placeholder="开始时间"
              style="width: 100%"
            />
          </el-form-item>

          <el-form-item label="结束时间" prop="endTime">
            <el-time-select
              v-model="form.endTime"
              :start="timeStart"
              :end="timeEnd"
              step="00:30"
              placeholder="结束时间"
              style="width: 100%"
            />
          </el-form-item>

          <el-form-item label="实验名称" prop="title">
            <el-input v-model="form.title" maxlength="100" show-word-limit placeholder="例如：数据结构上机实验" />
          </el-form-item>

          <el-form-item label="实验用途" prop="purpose">
            <el-input
              v-model="form.purpose"
              type="textarea"
              :rows="3"
              maxlength="500"
              show-word-limit
              placeholder="请填写实验内容、用途与注意事项"
            />
          </el-form-item>

          <el-form-item label="参与人数" prop="participantCount">
            <el-input-number v-model="form.participantCount" :min="1" :max="500" controls-position="right" />
          </el-form-item>

          <el-form-item label="备注" prop="remark">
            <el-input v-model="form.remark" maxlength="255" show-word-limit placeholder="选填" />
          </el-form-item>

          <el-form-item>
            <el-button type="primary" :loading="loading" @click="submit">提交预约</el-button>
            <el-button @click="router.back()">取消</el-button>
          </el-form-item>
        </el-form>
      </div>

      <aside class="content-card">
        <h2 class="section-title">预约规则</h2>
        <div class="reservation-rules">
          <p>单次最长预约：{{ options?.rules?.maxDurationHours || '-' }} 小时</p>
          <p>最多提前预约：{{ options?.rules?.advanceDays || '-' }} 天</p>
          <p>可预约日期：{{ minDate }} 至 {{ maxDate }}</p>
          <el-divider />
          <p>{{ options?.rules?.bookingRules || '请遵守实验室管理制度，按时到场并爱护设备。' }}</p>
        </div>
        <el-alert
          class="detail-lab-tip"
          type="info"
          :closable="false"
          title="预约提交后状态为“待审核”，审核通过后方可使用实验室。"
          style="margin-top: 18px"
        />
      </aside>
    </div>
  </div>
</template>
