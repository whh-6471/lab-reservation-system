<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  cancelReservation,
  fetchReservationDetail,
} from '@/api/reservation'
import { forceCancelReservation } from '@/api/admin'
import StatusTag from '@/components/StatusTag.vue'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  reservationId: { type: [Number, String], default: null },
  mode: { type: String, default: 'student' },
})
const emit = defineEmits(['update:modelValue', 'changed'])

const loading = ref(false)
const detail = ref(null)

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value),
})

const reservation = computed(() => detail.value?.reservation || null)
const audits = computed(() => detail.value?.audits || [])
const lab = computed(() => detail.value?.lab || null)
const canCancel = computed(() => props.mode === 'student' && detail.value?.canCancel)
const canForceCancel = computed(
  () =>
    props.mode === 'admin' &&
    ['PENDING', 'APPROVED'].includes(detail.value?.reservation?.status),
)

async function loadDetail() {
  if (!props.reservationId) {
    detail.value = null
    return
  }
  loading.value = true
  try {
    detail.value = await fetchReservationDetail(props.reservationId)
  } catch (error) {
    ElMessage.error(error?.message || '预约详情加载失败')
  } finally {
    loading.value = false
  }
}

watch(
  () => [props.modelValue, props.reservationId],
  ([open]) => {
    if (open) {
      loadDetail()
    }
  },
  { immediate: true },
)

async function handleCancel() {
  try {
    const { value } = await ElMessageBox.prompt('可以填写取消原因，方便后续查看。', '取消预约', {
      confirmButtonText: '确认取消',
      cancelButtonText: '暂不取消',
      inputPlaceholder: '取消原因（可选）',
      inputValidator: (v) => !v || v.length <= 255 || '取消原因不能超过 255 字',
      type: 'warning',
    })
    await cancelReservation(props.reservationId, value || '')
    ElMessage.success('预约已取消')
    emit('changed')
    visible.value = false
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.message || '取消预约失败')
    }
  }
}

async function handleForceCancel() {
  try {
    const { value } = await ElMessageBox.prompt('强制取消后不可恢复，请填写原因。', '强制取消预约', {
      confirmButtonText: '确认强制取消',
      cancelButtonText: '返回',
      inputPlaceholder: '强制取消原因（可选）',
      inputValidator: (v) => !v || v.length <= 255 || '原因不能超过 255 字',
      type: 'warning',
    })
    await forceCancelReservation(props.reservationId, value || '')
    ElMessage.success('预约已强制取消')
    emit('changed')
    visible.value = false
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.message || '强制取消失败')
    }
  }
}
</script>

<template>
  <el-drawer v-model="visible" title="预约详情" size="560px">
    <div v-loading="loading" class="detail-drawer">
      <template v-if="reservation">
        <div class="detail-title-row">
          <div>
            <h2>{{ reservation.title }}</h2>
            <p class="detail-subtitle">
              {{ reservation.labName }} · {{ reservation.labLocation }}
            </p>
          </div>
          <StatusTag :status="reservation.status" :text="reservation.statusText" />
        </div>

        <el-descriptions :column="2" border class="detail-descriptions">
          <el-descriptions-item label="实验室">{{ reservation.labName }}</el-descriptions-item>
          <el-descriptions-item label="位置">{{ reservation.labLocation || '-' }}</el-descriptions-item>
          <el-descriptions-item label="预约日期">{{ reservation.reservationDate }}</el-descriptions-item>
          <el-descriptions-item label="时间段">
            {{ reservation.startTime }} - {{ reservation.endTime }}
          </el-descriptions-item>
          <el-descriptions-item label="申请人">
            {{ reservation.applicantName }}（{{ reservation.applicantRoleText }}）
          </el-descriptions-item>
          <el-descriptions-item label="参与人数">{{ reservation.participantCount }} 人</el-descriptions-item>
          <el-descriptions-item label="实验用途" :span="2">{{ reservation.purpose }}</el-descriptions-item>
          <el-descriptions-item label="备注" :span="2">{{ reservation.remark || '-' }}</el-descriptions-item>
          <el-descriptions-item label="审核人">{{ reservation.auditUserName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="审核时间">{{ reservation.auditTime || '-' }}</el-descriptions-item>
          <el-descriptions-item v-if="reservation.rejectReason" label="驳回原因" :span="2">
            {{ reservation.rejectReason }}
          </el-descriptions-item>
          <el-descriptions-item v-if="reservation.cancelReason" label="取消原因" :span="2">
            {{ reservation.cancelReason }}
          </el-descriptions-item>
          <el-descriptions-item label="提交时间" :span="2">
            {{ reservation.createTime || '-' }}
          </el-descriptions-item>
        </el-descriptions>

        <el-alert
          v-if="lab"
          type="info"
          :closable="false"
          class="detail-lab-tip"
          :title="`${lab.name} · 容量 ${lab.capacity} 人 · 开放时间 ${lab.openStart} - ${lab.openEnd}`"
        />

        <h3 class="detail-section-title">审核记录</h3>
        <el-empty v-if="audits.length === 0" description="暂无审核记录" :image-size="64" />
        <el-timeline v-else>
          <el-timeline-item
            v-for="audit in audits"
            :key="audit.id"
            :timestamp="audit.createTime"
            placement="top"
          >
            <strong>{{ audit.actionText }}</strong>
            <span class="audit-actor"> · {{ audit.auditorName }}</span>
            <p v-if="audit.reason" class="audit-reason">{{ audit.reason }}</p>
          </el-timeline-item>
        </el-timeline>
      </template>
      <el-empty v-else-if="!loading" description="未找到预约详情" />
    </div>

    <template #footer>
      <div class="drawer-footer">
        <el-button @click="visible = false">关闭</el-button>
        <el-button v-if="canCancel" type="warning" @click="handleCancel">取消预约</el-button>
        <el-button v-if="canForceCancel" type="danger" @click="handleForceCancel">强制取消</el-button>
      </div>
    </template>
  </el-drawer>
</template>
