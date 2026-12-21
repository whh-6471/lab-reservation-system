<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchLabs } from '@/api/lab'
import PageHeader from '@/components/PageHeader.vue'
import StatusTag from '@/components/StatusTag.vue'

const router = useRouter()
const loading = ref(false)
const labs = ref([])
const total = ref(0)
const page = ref(0)
const pageSize = 9
const filters = reactive({ keyword: '', status: '' })

const statusOptions = [
  { label: '开放中', value: 'AVAILABLE' },
  { label: '维护中', value: 'MAINTENANCE' },
  { label: '已停用', value: 'CLOSED' },
]

async function loadLabs() {
  loading.value = true
  try {
    const params = { page: page.value, size: pageSize }
    if (filters.keyword.trim()) {
      params.keyword = filters.keyword.trim()
    }
    if (filters.status) {
      params.status = filters.status
    }
    const data = await fetchLabs(params)
    labs.value = data?.list || []
    total.value = data?.total || 0
  } catch (error) {
    ElMessage.error(error?.message || '实验室列表加载失败')
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 0
  loadLabs()
}

function reset() {
  filters.keyword = ''
  filters.status = ''
  search()
}

function onPageChange(nextPage) {
  page.value = nextPage - 1
  loadLabs()
}

function openLab(lab) {
  router.push({ name: 'lab-detail', params: { id: lab.id } })
}

function reserve(lab) {
  router.push({ name: 'reservation-create', query: { labId: lab.id } })
}

onMounted(loadLabs)
</script>

<template>
  <div>
    <PageHeader
      eyebrow="STUDENT"
      title="实验室预约"
      description="浏览开放实验室，查看可预约时段，并提交实验预约申请。"
    >
      <template #actions>
        <el-button @click="loadLabs">刷新</el-button>
      </template>
    </PageHeader>

    <div class="content-card">
      <div class="filter-row">
        <el-input
          v-model="filters.keyword"
          class="filter-keyword"
          placeholder="搜索实验室名称、编号或位置"
          clearable
          @keyup.enter="search"
        />
        <el-select v-model="filters.status" placeholder="实验室状态" clearable>
          <el-option
            v-for="option in statusOptions"
            :key="option.value"
            :label="option.label"
            :value="option.value"
          />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <div v-loading="loading" class="lab-grid">
        <article v-for="lab in labs" :key="lab.id" class="lab-card">
          <img v-if="lab.imageUrl" :src="lab.imageUrl" :alt="`${lab.name} 封面`" class="lab-cover" />
          <div class="lab-card-body">
            <div class="lab-card-head">
              <div>
                <h2>{{ lab.name }}</h2>
                <p class="lab-code">{{ lab.code }}</p>
              </div>
              <StatusTag :status="lab.status" :text="lab.statusText" />
            </div>
            <dl class="lab-meta">
              <div>
                <dt>位置</dt>
                <dd>{{ lab.location }}</dd>
              </div>
              <div>
                <dt>容量</dt>
                <dd>{{ lab.capacity }} 人</dd>
              </div>
              <div>
                <dt>开放</dt>
                <dd>{{ lab.openStart }} - {{ lab.openEnd }}</dd>
              </div>
            </dl>
            <p class="lab-description">{{ lab.description || '暂无实验室简介' }}</p>
          </div>
          <div class="lab-card-actions">
            <el-button @click="openLab(lab)">查看时段</el-button>
            <el-button v-if="lab.status === 'AVAILABLE'" type="primary" @click="reserve(lab)">
              去预约
            </el-button>
          </div>
        </article>
      </div>

      <el-empty v-if="!loading && labs.length === 0" description="没有匹配的实验室" />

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
  </div>
</template>
