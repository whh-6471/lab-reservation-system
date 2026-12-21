<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { batchCancelReservations, fetchAdminReservations } from '@/api/admin'
import { fetchLabs } from '@/api/lab'
import PageHeader from '@/components/PageHeader.vue'
import ReservationDetailDrawer from '@/components/ReservationDetailDrawer.vue'
import StatusTag from '@/components/StatusTag.vue'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(0)
const pageSize = 10
const labs = ref([])
const tableRef = ref()
const selectedRows = ref([])
const drawerVisible = ref(false)
const selectedId = ref(null)
const filters = reactive({ status: '', labId: null, keyword: '', date: '' })

const statusOptions = [
  { label: '待审核', value: 'PENDING' },
  { label: '已通过', value: 'APPROVED' },
  { label: '已驳回', value: 'REJECTED' },
  { label: '已取消', value: 'CANCELLED' },
  { label: '已过期', value: 'EXPIRED' },
]

async function loadRows() {
  loading.value = true
  try {
    const params = { page: page.value, size: pageSize }
    if (filters.status) params.status = filters.status
    if (filters.labId) params.labId = filters.labId
    if (filters.keyword.trim()) params.keyword = filters.keyword.trim()
    if (filters.date) params.date = filters.date
    const data = await fetchAdminReservations(params)
    rows.value = data?.list || []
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
  loadRows()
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
  loadRows()
}

function openDetail(id) {
  selectedId.value = id
  drawerVisible.value = true
}

function handleSelectionChange(selection) {
  selectedRows.value = selection
}

async function batchCancel() {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请先勾选需要取消的预约')
    return
  }
  try {
    const { value } = await ElMessageBox.prompt(
      `将强制取消选中的 ${selectedRows.value.length} 条预约，请填写原因。`,
      '批量强制取消',
      {
        confirmButtonText: '确认取消',
        cancelButtonText: '返回',
        inputPlaceholder: '取消原因（可选）',
        inputValidator: (v) => !v || v.length <= 255 || '原因不能超过 255 字',
        type: 'warning',
      },
    )
    const result = await batchCancelReservations(
      selectedRows.value.map((row) => row.id),
      value || '',
    )
    ElMessage.success(`已取消 ${result?.cancelled ?? 0} 条预约`)
    tableRef.value?.clearSelection()
    await loadRows()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.message || '批量取消失败')
    }
  }
}

async function reloadAfterChange() {
  await loadRows()
}

onMounted(async () => {
  await loadLabs()
  await loadRows()
})
</script>

<template>
  <div>
    <PageHeader
      eyebrow="ADMIN"
      title="预约管理"
      description="查看全站预约，强制取消违规或冲突的预约，支持批量处理。"
    >
      <template #actions>
        <el-button type="danger" plain :disabled="selectedRows.length === 0" @click="batchCancel">
          批量强制取消{{ selectedRows.length ? `（${selectedRows.length}）` : '' }}
        </el-button>
        <el-button @click="loadRows">刷新</el-button>
      </template>
    </PageHeader>

    <div class="content-card">
      <div class="filter-row">
        <el-input
          v-model="filters.keyword"
          class="filter-keyword"
          placeholder="搜索实验名称、实验室或申请人"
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

      <el-table
        ref="tableRef"
        v-loading="loading"
        :data="rows"
        row-key="id"
        empty-text="暂无预约记录"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="46" />
        <el-table-column prop="title" label="实验名称" min-width="160" show-overflow-tooltip />
        <el-table-column prop="labName" label="实验室" min-width="120" />
        <el-table-column label="申请人" width="100">
          <template #default="{ row }">{{ row.applicantName }}</template>
        </el-table-column>
        <el-table-column label="日期 / 时段" min-width="150">
          <template #default="{ row }">
            <div>{{ row.reservationDate }}</div>
            <div class="muted-text">{{ row.startTime }} - {{ row.endTime }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="92">
          <template #default="{ row }">
            <StatusTag :status="row.status" :text="row.statusText" />
          </template>
        </el-table-column>
        <el-table-column label="详情" width="84" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row.id)">查看</el-button>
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
      mode="admin"
      @changed="reloadAfterChange"
    />
  </div>
</template>
