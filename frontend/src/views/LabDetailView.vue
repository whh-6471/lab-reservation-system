<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchLab, fetchLabEquipments, fetchLabSchedule } from '@/api/lab'
import PageHeader from '@/components/PageHeader.vue'
import StatusTag from '@/components/StatusTag.vue'

const route = useRoute()
const router = useRouter()
const labId = route.params.id

const lab = ref(null)
const equipments = ref([])
const schedule = ref(null)
const date = ref(todayString())
const loading = ref(false)
const scheduleLoading = ref(false)

const availableCount = computed(() => schedule.value?.availableCount || 0)

function todayString() {
  const now = new Date()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  return `${now.getFullYear()}-${month}-${day}`
}

async function loadBase() {
  loading.value = true
  try {
    const [labData, equipmentData] = await Promise.all([
      fetchLab(labId),
      fetchLabEquipments(labId),
    ])
    lab.value = labData
    equipments.value = equipmentData || []
  } catch (error) {
    ElMessage.error(error?.message || '实验室详情加载失败')
  } finally {
    loading.value = false
  }
}

async function loadSchedule() {
  if (!labId || !date.value) {
    return
  }
  scheduleLoading.value = true
  try {
    schedule.value = await fetchLabSchedule(labId, date.value)
  } catch (error) {
    ElMessage.error(error?.message || '时段加载失败')
  } finally {
    scheduleLoading.value = false
  }
}

function reserveSlot(slot) {
  if (slot.occupied || slot.ended) {
    return
  }
  router.push({
    name: 'reservation-create',
    query: {
      labId,
      date: date.value,
      start: slot.start,
      end: slot.end,
    },
  })
}

function reserveLab() {
  router.push({
    name: 'reservation-create',
    query: { labId, date: date.value },
  })
}

onMounted(async () => {
  await loadBase()
  await loadSchedule()
})
</script>

<template>
  <div v-loading="loading">
    <PageHeader
      eyebrow="LABORATORY"
      :title="lab?.name || '实验室详情'"
      :description="lab ? `${lab.code} · ${lab.location} · 容量 ${lab.capacity} 人` : ''"
    >
      <template #actions>
        <el-button @click="router.back()">返回</el-button>
        <el-button
          v-if="lab?.status === 'AVAILABLE'"
          type="primary"
          @click="reserveLab"
        >
          预约本实验室
        </el-button>
      </template>
    </PageHeader>

    <div v-if="lab" class="detail-layout">
      <div>
        <div class="content-card">
          <img
            v-if="lab.imageUrl"
            :src="lab.imageUrl"
            :alt="`${lab.name} 封面`"
            class="lab-detail-cover"
          />
          <div class="detail-title-row">
            <div>
              <h2>{{ lab.name }}</h2>
              <p class="detail-subtitle">{{ lab.code }} · {{ lab.location }}</p>
            </div>
            <StatusTag :status="lab.status" :text="lab.statusText" />
          </div>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="实验室编号">{{ lab.code }}</el-descriptions-item>
            <el-descriptions-item label="容量">{{ lab.capacity }} 人</el-descriptions-item>
            <el-descriptions-item label="开放时间">{{ lab.openStart }} - {{ lab.openEnd }}</el-descriptions-item>
            <el-descriptions-item label="状态">{{ lab.statusText }}</el-descriptions-item>
            <el-descriptions-item label="简介" :span="2">{{ lab.description || '暂无' }}</el-descriptions-item>
          </el-descriptions>
        </div>

        <div class="content-card" style="margin-top: 18px">
          <div class="page-header" style="margin-bottom: 14px">
            <div>
              <h2 class="section-title" style="margin-bottom: 4px">每日可预约时段</h2>
              <p class="muted-text">选择日期后查看时段，点击空闲时段可直接进入预约表单。</p>
            </div>
            <el-date-picker
              v-model="date"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择日期"
              :clearable="false"
              style="width: 160px"
              @change="loadSchedule"
            />
          </div>

          <div v-loading="scheduleLoading" style="min-height: 120px">
            <div class="filter-row" style="margin-bottom: 14px">
              <el-tag type="info" effect="plain">当日可用 {{ availableCount }} 个时段</el-tag>
              <span class="muted-text">已占用、已结束的时段不可选择；预约仍需教师审核。</span>
            </div>
            <div class="slot-grid">
              <el-button
                v-for="slot in schedule?.slots || []"
                :key="`${slot.start}-${slot.end}`"
                class="slot-button"
                :class="{ 'is-occupied': slot.occupied || slot.ended }"
                :disabled="slot.occupied || slot.ended"
                @click="reserveSlot(slot)"
              >
                {{ slot.start }} - {{ slot.end }}
                <el-tag
                  v-if="slot.occupied"
                  type="danger"
                  size="small"
                  effect="plain"
                >
                  已占用
                </el-tag>
                <el-tag v-else-if="slot.ended" type="info" size="small" effect="plain">已结束</el-tag>
                <el-tag v-else type="success" size="small" effect="plain">可预约</el-tag>
              </el-button>
            </div>
          </div>
        </div>
      </div>

      <aside>
        <div class="content-card">
          <h2 class="section-title">实验室设备</h2>
          <el-empty v-if="equipments.length === 0" description="暂无设备台账" :image-size="64" />
          <div v-else class="equipment-list">
            <div v-for="equipment in equipments" :key="equipment.id" class="equipment-item">
              <div>
                <strong>{{ equipment.name }}</strong>
                <div class="muted-text">{{ equipment.code }} · {{ equipment.model || equipment.category || '通用' }}</div>
              </div>
              <StatusTag :status="equipment.status" :text="equipment.statusText" />
            </div>
          </div>
        </div>
      </aside>
    </div>
  </div>
</template>
