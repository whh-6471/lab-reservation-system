<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchLabs } from '@/api/lab'
import { fetchMyReservations } from '@/api/reservation'
import PageHeader from '@/components/PageHeader.vue'
import ReservationDetailDrawer from '@/components/ReservationDetailDrawer.vue'
import StatusTag from '@/components/StatusTag.vue'

const loading = ref(false)
const reservations = ref([])
const total = ref(0)
const page = ref(0)
const pageSize = 10
const labs = ref([])
const drawerVisible = ref(false)
const selectedId = ref(null)

const filters = reactive({
  status: '',
  labId: null,
  keyword: '',
  date: '',
})

const statusOptions = [
  { label: '待审核', value: 'PENDING' },
  { label: '已通过', value: 'APPROVED' },
  { label: '已驳回', value: 'REJECTED' },
  { label: '已取消', value: 'CANCELLED' },
  { label: '已过期', value: 'EXPIRED' },
]

async function loadReservations() {
  loading.value = true
  try {
    const params = { page: page.value, size: pageSize }
    if (filters.status) params.status = filters.status
    if (filters.labId) params.labId = filters.labId
    if (filters.keyword.trim()) params.keyword = filters.keyword.trim()
    if (filters.date) params.date = filters.date
    const data = await fetchMyReservations(params)
    reservations.value = data?.list || []
    total.value = data?.total || 0
  } catch (error) {
    ElMessage.error(error?.message || '预约列表加载失败')
  } finally {
    loading.value = false
  }
}

async function loadLabs() {
  try {
    const data = await fetchLabs({ page: 0, size: 100 })
    labs.value = data?.list || []
  } catch {
    labs.value = []
  }
}

function search() {
  page.value = 0
  loadReservations()
}

function reset() {
  filters.status = ''
  filters.labId = null
  filters.keyword = ''
  filters.date = ''
  search()
}

function onPageChange(nextPage) {
  page.value = nextPage - 1
  loadReservations()
}

function openDetail(id) {
  selectedId.value = id
  drawerVisible.value = true
}

onMounted(async () => {
  await loadLabs()
  await loadReservations()
})
</script>

<template>
  <div>
    <PageHeader
      eyebrow="MY RESERVATIONS"
      title="我的预约"
      description="查看预约状态、审核进度与审核记录，并在开始前取消预约。"
    >
      <template #actions>
        <el-button type="primary" @click="$router.push({ name: 'reservation-create' })">新建预约</el-button>
      </template>
    </PageHeader>

    <div class="content-card">
      <div class="filter-row">
        <el-input
          v-model="filters.keyword"
          class="filter-keyword"
          placeholder="搜索实验名称或实验室"
          clearable
          @keyup.enter="search"
        />
        <el-select v-model="filters.status" placeholder="预约状态" clearable>
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-select v-model="filters.labId" placeholder="实验室" clearable filterable>
          <el-option v-for="lab in labs" :key="lab.id" :label="lab.name" :value="lab.id" />
        </el-select>
        <el-date-picker
          v-model="filters.date"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="预约日期"
          clearable
        />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="reservations" row-key="id" empty-text="暂无预约记录">
        <el-table-column prop="labName" label="实验室" min-width="140" />
        <el-table-column prop="title" label="实验名称" min-width="170" show-overflow-tooltip />
        <el-table-column label="日期 / 时段" min-width="170">
          <template #default="{ row }">
            <div>{{ row.reservationDate }}</div>
            <div class="muted-text">{{ row.startTime }} - {{ row.endTime }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="96">
          <template #default="{ row }">
            <StatusTag :status="row.status" :text="row.statusText" />
          </template>
        </el-table-column>
        <el-table-column prop="auditUserName" label="审核人" width="100">
          <template #default="{ row }">{{ row.auditUserName || '-' }}</template>
        </el-table-column>
        <el-table-column label="提交时间" min-width="150">
          <template #default="{ row }">{{ row.createTime || '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row.id)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="total > pageSize" class="table-pagination">
        <el-pagination
          background
          layout="total, prev, pager, next"
          :total="total"
          :page-size="pageSize"
          :current-page="page + 1"
          @current-change="onPageChange"
        />
      </div>
    </div>

    <ReservationDetailDrawer
      v-model="drawerVisible"
      :reservation-id="selectedId"
      mode="student"
      @changed="loadReservations"
    />
  </div>
</template>
