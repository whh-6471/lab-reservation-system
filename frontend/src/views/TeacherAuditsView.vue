<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchLabs } from '@/api/lab'
import { auditReservation, fetchTeacherAudits } from '@/api/teacher'
import PageHeader from '@/components/PageHeader.vue'
import ReservationDetailDrawer from '@/components/ReservationDetailDrawer.vue'
import StatusTag from '@/components/StatusTag.vue'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(0)
const pageSize = 10
const activeTab = ref('pending')
const labs = ref([])
const drawerVisible = ref(false)
const selectedId = ref(null)
const auditDialogVisible = ref(false)
const auditSubmitting = ref(false)
const auditRow = ref(null)

const filters = reactive({
  labId: null,
  keyword: '',
  date: '',
})

const auditForm = reactive({
  action: 'APPROVE',
  reason: '',
})

async function loadAudits() {
  loading.value = true
  try {
    const params = { tab: activeTab.value, page: page.value, size: pageSize }
    if (filters.labId) params.labId = filters.labId
    if (filters.keyword.trim()) params.keyword = filters.keyword.trim()
    if (filters.date) params.date = filters.date
    const data = await fetchTeacherAudits(params)
    rows.value = data?.list || []
    total.value = data?.total || 0
  } catch (error) {
    ElMessage.error(error?.message || '审核列表加载失败')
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
  loadAudits()
}

function reset() {
  filters.labId = null
  filters.keyword = ''
  filters.date = ''
  search()
}

function changeTab() {
  page.value = 0
  loadAudits()
}

function onPageChange(nextPage) {
  page.value = nextPage - 1
  loadAudits()
}

function openDetail(id) {
  selectedId.value = id
  drawerVisible.value = true
}

function openAudit(row) {
  auditRow.value = row
  auditForm.action = 'APPROVE'
  auditForm.reason = ''
  auditDialogVisible.value = true
}

async function submitAudit() {
  if (!auditRow.value) return
  if (auditForm.action === 'REJECT' && !auditForm.reason.trim()) {
    ElMessage.warning('驳回时请填写驳回理由')
    return
  }
  auditSubmitting.value = true
  try {
    await auditReservation(auditRow.value.id, {
      action: auditForm.action,
      reason: auditForm.reason.trim(),
    })
    ElMessage.success(auditForm.action === 'APPROVE' ? '已通过该预约' : '已驳回该预约')
    auditDialogVisible.value = false
    await loadAudits()
  } catch (error) {
    ElMessage.error(error?.message || '审核操作失败')
  } finally {
    auditSubmitting.value = false
  }
}

onMounted(async () => {
  await loadLabs()
  await loadAudits()
})
</script>

<template>
  <div>
    <PageHeader
      eyebrow="TEACHER"
      title="预约审核"
      description="处理待审核预约，查看已审核记录；审核通过后方可使用实验室。"
    >
      <template #actions>
        <el-button @click="loadAudits">刷新</el-button>
      </template>
    </PageHeader>

    <div class="content-card">
      <el-tabs v-model="activeTab" @tab-change="changeTab">
        <el-tab-pane label="待审核" name="pending" />
        <el-tab-pane label="我审核过的" name="audited" />
      </el-tabs>

      <div class="filter-row">
        <el-input
          v-model="filters.keyword"
          class="filter-keyword"
          placeholder="搜索实验名称或申请人"
          clearable
          @keyup.enter="search"
        />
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

      <el-table v-loading="loading" :data="rows" row-key="id" :empty-text="activeTab === 'pending' ? '暂无待审核预约' : '暂无审核记录'">
        <el-table-column prop="title" label="实验名称" min-width="170" show-overflow-tooltip />
        <el-table-column prop="labName" label="实验室" min-width="130" />
        <el-table-column label="申请人" width="120">
          <template #default="{ row }">
            <div>{{ row.applicantName }}</div>
            <div class="muted-text">{{ row.applicantRoleText }}</div>
          </template>
        </el-table-column>
        <el-table-column label="日期 / 时段" min-width="160">
          <template #default="{ row }">
            <div>{{ row.reservationDate }}</div>
            <div class="muted-text">{{ row.startTime }} - {{ row.endTime }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="participantCount" label="人数" width="70" />
        <el-table-column label="状态" width="96">
          <template #default="{ row }">
            <StatusTag :status="row.status" :text="row.statusText" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link @click="openDetail(row.id)">详情</el-button>
            <el-button
              v-if="activeTab === 'pending' && row.status === 'PENDING'"
              link
              type="primary"
              @click="openAudit(row)"
            >
              审核
            </el-button>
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

    <el-dialog v-model="auditDialogVisible" title="审核预约" width="480px">
      <div v-if="auditRow">
        <p class="muted-text" style="margin-top: 0">
          {{ auditRow.applicantName }} · {{ auditRow.labName }} · {{ auditRow.reservationDate }}
          {{ auditRow.startTime }} - {{ auditRow.endTime }}
        </p>
        <el-form label-position="top">
          <el-form-item label="审核结果" required>
            <el-radio-group v-model="auditForm.action">
              <el-radio value="APPROVE">通过</el-radio>
              <el-radio value="REJECT">驳回</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item :label="auditForm.action === 'REJECT' ? '驳回理由（必填）' : '审核备注（选填）'">
            <el-input
              v-model="auditForm.reason"
              type="textarea"
              :rows="3"
              maxlength="255"
              show-word-limit
              placeholder="请填写审核意见或驳回理由"
            />
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="auditDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="auditSubmitting" @click="submitAudit">确认提交</el-button>
      </template>
    </el-dialog>

    <ReservationDetailDrawer
      v-model="drawerVisible"
      :reservation-id="selectedId"
      mode="teacher"
      @changed="loadAudits"
    />
  </div>
</template>
