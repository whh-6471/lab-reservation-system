<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createClassroom,
  deleteClassroom,
  fetchClassroomFilters,
  fetchClassrooms,
  updateClassroom,
} from '@/api/resource'
import PageHeader from '@/components/PageHeader.vue'
import StatusTag from '@/components/StatusTag.vue'

const loading = ref(false)
const rows = ref([])
const floors = ref([])
const mediaTypes = ref([])
const summary = ref(null)
const dialogVisible = ref(false)
const dialogTitle = ref('新增教室')
const editingId = ref(null)
const submitting = ref(false)
const formRef = ref()
const filters = reactive({ floorNo: null, status: '', keyword: '' })

const statusOptions = [
  { label: '空闲', value: 'FREE' },
  { label: '使用中', value: 'IN_USE' },
  { label: '维护中', value: 'MAINTENANCE' },
]

const form = reactive({
  floorNo: 1,
  roomNo: 1,
  capacity: 60,
  mediaType: '多媒体',
  status: 'FREE',
  remark: '',
})

const roomCodePreview = computed(() => `1${form.floorNo || ''}${String(form.roomNo || '').padStart(2, '0')}`)

const rules = {
  floorNo: [{ required: true, message: '请选择楼层', trigger: 'change' }],
  roomNo: [{ required: true, message: '请输入房间序号', trigger: 'change' }],
  capacity: [{ required: true, message: '请输入容纳人数', trigger: 'change' }],
  status: [{ required: true, message: '请选择教室状态', trigger: 'change' }],
}

async function loadRows() {
  loading.value = true
  try {
    const params = {}
    if (filters.floorNo) params.floorNo = filters.floorNo
    if (filters.status) params.status = filters.status
    if (filters.keyword.trim()) params.keyword = filters.keyword.trim()
    rows.value = await fetchClassrooms(params)
  } catch (error) {
    ElMessage.error(error?.message || '教室列表加载失败')
  } finally {
    loading.value = false
  }
}

async function loadMeta() {
  try {
    const data = await fetchClassroomFilters()
    floors.value = data?.floors || []
    mediaTypes.value = data?.mediaTypes || []
    summary.value = data
  } catch {
    // 元数据失败不阻塞列表
  }
}

function search() {
  loadRows()
}

function resetFilters() {
  filters.floorNo = null
  filters.status = ''
  filters.keyword = ''
  loadRows()
}

function resetForm() {
  Object.assign(form, {
    floorNo: 1,
    roomNo: 1,
    capacity: 60,
    mediaType: '多媒体',
    status: 'FREE',
    remark: '',
  })
  formRef.value?.clearValidate()
}

function openCreate() {
  editingId.value = null
  dialogTitle.value = '新增教室'
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  dialogTitle.value = '编辑教室'
  Object.assign(form, {
    floorNo: row.floorNo,
    roomNo: row.roomNo,
    capacity: row.capacity,
    mediaType: row.mediaType || '',
    status: row.status,
    remark: row.remark || '',
  })
  formRef.value?.clearValidate()
  dialogVisible.value = true
}

async function submit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const payload = {
      floorNo: form.floorNo,
      roomNo: form.roomNo,
      capacity: form.capacity,
      mediaType: form.mediaType.trim(),
      status: form.status,
      remark: form.remark.trim(),
    }
    if (editingId.value) {
      await updateClassroom(editingId.value, payload)
      ElMessage.success('教室已更新')
    } else {
      await createClassroom(payload)
      ElMessage.success('教室已新增')
    }
    dialogVisible.value = false
    await Promise.all([loadRows(), loadMeta()])
  } catch (error) {
    ElMessage.error(error?.message || '保存教室失败')
  } finally {
    submitting.value = false
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除教室“${row.roomCode}”吗？`, '删除教室', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await deleteClassroom(row.id)
    ElMessage.success('教室已删除')
    await Promise.all([loadRows(), loadMeta()])
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.message || '删除教室失败')
    }
  }
}

onMounted(async () => {
  await loadMeta()
  await loadRows()
})
</script>

<template>
  <div>
    <PageHeader
      eyebrow="ADMIN"
      title="教室管理"
      description="维护教学楼教室、容量、多媒体类型与空闲状态。"
    >
      <template #actions>
        <el-button type="primary" @click="openCreate">新增教室</el-button>
        <el-button @click="loadRows">刷新</el-button>
      </template>
    </PageHeader>

    <div class="content-card">
      <div class="filter-row">
        <el-input
          v-model="filters.keyword"
          class="filter-keyword"
          placeholder="搜索教室编号或备注"
          clearable
          @keyup.enter="search"
        />
        <el-select v-model="filters.floorNo" placeholder="楼层" clearable>
          <el-option v-for="floor in floors" :key="floor" :label="`${floor} 楼`" :value="floor" />
        </el-select>
        <el-select v-model="filters.status" placeholder="状态" clearable>
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="resetFilters">重置</el-button>
      </div>

      <div v-if="summary" class="filter-row">
        <el-tag type="info" effect="plain">教室 {{ summary.total }} 间</el-tag>
        <el-tag type="success" effect="plain">空闲 {{ summary.free }} 间</el-tag>
        <el-tag type="warning" effect="plain">使用中 {{ summary.inUse }} 间</el-tag>
        <el-tag effect="plain">维护中 {{ summary.maintenance }} 间</el-tag>
      </div>

      <el-table v-loading="loading" :data="rows" row-key="id" empty-text="暂无教室">
        <el-table-column prop="roomCode" label="教室编号" width="110" />
        <el-table-column prop="buildingName" label="教学楼" min-width="130" />
        <el-table-column prop="floorNo" label="楼层" width="80" />
        <el-table-column prop="capacity" label="容纳人数" width="96" />
        <el-table-column prop="mediaType" label="多媒体类型" min-width="120" />
        <el-table-column label="状态" width="96">
          <template #default="{ row }">
            <StatusTag :status="row.status" :text="row.statusText" />
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="楼层" prop="floorNo">
          <el-input-number v-model="form.floorNo" :min="1" :max="5" controls-position="right" />
        </el-form-item>
        <el-form-item label="房间序号" prop="roomNo">
          <el-input-number v-model="form.roomNo" :min="1" :max="20" controls-position="right" />
        </el-form-item>
        <el-form-item label="教室编号">
          <el-tag type="info" effect="plain">{{ roomCodePreview }}</el-tag>
          <span class="muted-text" style="margin-left: 8px">由楼层与序号自动生成</span>
        </el-form-item>
        <el-form-item label="容纳人数" prop="capacity">
          <el-input-number v-model="form.capacity" :min="1" :max="300" controls-position="right" />
        </el-form-item>
        <el-form-item label="多媒体类型">
          <el-select
            v-model="form.mediaType"
            allow-create
            filterable
            clearable
            placeholder="选择或输入类型"
            style="width: 100%"
          >
            <el-option v-for="type in mediaTypes" :key="type" :label="type" :value="type" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" style="width: 100%">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" maxlength="255" show-word-limit placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
