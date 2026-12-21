<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchDashboardStats } from '@/api/admin'
import EChart from '@/components/EChart.vue'
import PageHeader from '@/components/PageHeader.vue'
import StatusTag from '@/components/StatusTag.vue'

const loading = ref(false)
const stats = ref(null)

const summaryCards = computed(() => {
  const data = stats.value || {}
  return [
    { label: '用户总数', value: data.userCount ?? 0, hint: `学生 ${data.studentCount ?? 0} · 教师 ${data.teacherCount ?? 0}` },
    { label: '实验室', value: data.labCount ?? 0, hint: '已登记实验室数量' },
    { label: '设备台账', value: data.equipmentCount ?? 0, hint: '设备记录总数' },
    { label: '预约总数', value: data.reservationCount ?? 0, hint: `今日预约 ${data.todayCount ?? 0}` },
    { label: '待审核', value: data.pendingCount ?? 0, hint: '等待教师处理' },
    { label: '已通过', value: data.approvedCount ?? 0, hint: '审核通过的预约' },
  ]
})

const statusItems = computed(() => {
  const counts = stats.value?.statusCounts || {}
  return [
    { status: 'PENDING', label: '待审核', value: counts.PENDING ?? 0 },
    { status: 'APPROVED', label: '已通过', value: counts.APPROVED ?? 0 },
    { status: 'REJECTED', label: '已驳回', value: counts.REJECTED ?? 0 },
    { status: 'CANCELLED', label: '已取消', value: counts.CANCELLED ?? 0 },
    { status: 'EXPIRED', label: '已过期', value: counts.EXPIRED ?? 0 },
  ]
})

const trend = computed(() => stats.value?.trend || [])
const rank = computed(() => stats.value?.rank || [])
const recent = computed(() => stats.value?.recent || [])

const axisLabel = { color: '#7b8798', fontSize: 12 }
const splitLine = { lineStyle: { color: '#edf2f8' } }

const trendOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  grid: { left: 42, right: 20, top: 28, bottom: 34 },
  xAxis: {
    type: 'category',
    boundaryGap: false,
    data: trend.value.map((item) => item.label),
    axisLabel,
    axisLine: { lineStyle: { color: '#dbe3ee' } },
    axisTick: { show: false },
  },
  yAxis: {
    type: 'value',
    minInterval: 1,
    axisLabel,
    splitLine,
  },
  series: [
    {
      name: '预约量',
      type: 'line',
      smooth: true,
      symbol: 'circle',
      symbolSize: 7,
      data: trend.value.map((item) => item.count),
      lineStyle: { width: 3, color: '#2563eb' },
      itemStyle: { color: '#2563eb' },
      areaStyle: { color: 'rgba(37, 99, 235, 0.10)' },
    },
  ],
}))

const statusOption = computed(() => ({
  color: ['#f59e0b', '#16a34a', '#dc2626', '#94a3b8', '#64748b'],
  tooltip: { trigger: 'item', formatter: '{b}: {c} 条（{d}%）' },
  legend: {
    bottom: 0,
    icon: 'circle',
    itemWidth: 9,
    itemHeight: 9,
    textStyle: { color: '#516074', fontSize: 12 },
  },
  series: [
    {
      type: 'pie',
      radius: ['46%', '70%'],
      center: ['50%', '44%'],
      avoidLabelOverlap: true,
      itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
      label: { show: false },
      data: statusItems.value.map((item) => ({ name: item.label, value: item.value })),
    },
  ],
}))

const rankOption = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  grid: { left: 112, right: 42, top: 16, bottom: 16 },
  xAxis: {
    type: 'value',
    minInterval: 1,
    axisLabel,
    splitLine,
  },
  yAxis: {
    type: 'category',
    inverse: true,
    data: rank.value.map((item) => item.labName),
    axisLabel: { color: '#516074', fontSize: 12, width: 96, overflow: 'truncate' },
    axisLine: { lineStyle: { color: '#dbe3ee' } },
    axisTick: { show: false },
  },
  series: [
    {
      type: 'bar',
      barMaxWidth: 18,
      data: rank.value.map((item) => item.total),
      itemStyle: { color: '#2563eb', borderRadius: [0, 4, 4, 0] },
      label: { show: true, position: 'right', color: '#516074', fontSize: 12 },
    },
  ],
}))

async function loadStats() {
  loading.value = true
  try {
    stats.value = await fetchDashboardStats()
  } catch (error) {
    ElMessage.error(error?.message || '看板数据加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(loadStats)
</script>

<template>
  <div v-loading="loading">
    <PageHeader
      eyebrow="ADMIN"
      title="数据看板"
      description="掌握实验室、设备与预约的整体运行情况，图表由 ECharts 渲染。"
    >
      <template #actions>
        <el-button @click="loadStats">刷新数据</el-button>
      </template>
    </PageHeader>

    <div class="stat-grid">
      <div v-for="card in summaryCards" :key="card.label" class="stat-card">
        <p class="stat-label">{{ card.label }}</p>
        <p class="stat-value">{{ card.value }}</p>
        <p class="stat-hint">{{ card.hint }}</p>
      </div>
    </div>

    <div class="dashboard-grid">
      <div class="chart-card content-card">
        <h2>近 7 天预约趋势</h2>
        <EChart :option="trendOption" height="300px" label="近 7 天预约趋势折线图" />
      </div>

      <div class="chart-card content-card">
        <h2>预约状态分布</h2>
        <EChart :option="statusOption" height="300px" label="预约状态分布环形图" />
      </div>
    </div>

    <div class="dashboard-grid">
      <div class="chart-card content-card">
        <h2>实验室预约量排行</h2>
        <EChart :option="rankOption" height="300px" label="实验室预约量排行条形图" />
      </div>

      <div class="chart-card content-card">
        <h2>最新预约</h2>
        <el-table :data="recent" size="small" empty-text="暂无预约">
          <el-table-column prop="title" label="实验名称" min-width="120" show-overflow-tooltip />
          <el-table-column prop="labName" label="实验室" min-width="100" />
          <el-table-column prop="applicantName" label="申请人" width="90" />
          <el-table-column label="状态" width="88">
            <template #default="{ row }">
              <StatusTag :status="row.status" :text="row.statusText" />
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>
  </div>
</template>
