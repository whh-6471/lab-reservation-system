<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createLab, deleteLab, fetchLabs, updateLab, uploadLabImage } from '@/api/lab'
import PageHeader from '@/components/PageHeader.vue'
import StatusTag from '@/components/StatusTag.vue'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(0)
const pageSize = 10
const filters = reactive({ keyword: '', status: '' })
const dialogVisible = ref(false)
const dialogTitle = ref('新增实验室')
const editingId = ref(null)
const submitting = ref(false)
const uploading = ref(false)
const formRef = ref()

const statusOptions = [
  { label: '开放中', value: 'AVAILABLE' },
  { label: '维护中', value: 'MAINTENANCE' },
  { label: '已停用', value: 'CLOSED' },
]

const form = reactive({
  code: '',
  name: '',
  location: '',
  capacity: 30,
  openStart: '08:00',
  openEnd: '22:00',
  description: '',
  imageUrl: '',
  status: 'AVAILABLE',
})

const rules = {
  code: [{ required: true, message: '请输入实验室编号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入实验室名称', trigger: 'blur' }],
  location: [{ required: true, message: '请输入实验室位置', trigger: 'blur' }],
  capacity: [{ required: true, message: '请输入容量', trigger: 'change' }],
  openStart: [{ required: true, message: '请选择开放开始时间', trigger: 'change' }],
  openEnd: [{ required: true, message: '请选择开放结束时间', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }],
}

async function loadRows() {
  loading.value = true
  try {
    const params = { page: page.value, size: pageSize }
    if (filters.keyword.trim()) params.keyword = filters.keyword.trim()
    if (filters.status) params.status = filters.status
    const data = await fetchLabs(params)
    rows.value = data?.list || []
    total.value = data?.total || 0
  } catch (error) {
    ElMessage.error(error?.message || '实验室列表加载失败')
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 0
  loadRows()
}

function resetFilters() {
  filters.keyword = ''
  filters.status = ''
  search()
}

function onPageChange(nextPage) {
  page.value = nextPage - 1
  loadRows()
}

function resetForm() {
  Object.assign(form, {
    code: '',
    name: '',
    location: '',
    capacity: 30,
    openStart: '08:00',
    openEnd: '22:00',
    description: '',
    imageUrl: '',
    status: 'AVAILABLE',
  })
  formRef.value?.clearValidate()
}

function openCreate() {
  editingId.value = null
  dialogTitle.value = '新增实验室'
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  dialogTitle.value = '编辑实验室'
  Object.assign(form, {
    code: row.code,
    name: row.name,
    location: row.location,
    capacity: row.capacity,
    openStart: row.openStart,
    openEnd: row.openEnd,
    description: row.description || '',
    imageUrl: row.imageUrl || '',
    status: row.status,
  })
  formRef.value?.clearValidate()
  dialogVisible.value = true
}

async function submit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  if (form.openStart >= form.openEnd) {
    ElMessage.warning('开放结束时间必须晚于开始时间')
    return
  }
  submitting.value = true
  try {
    const payload = {
      code: form.code.trim(),
      name: form.name.trim(),
      location: form.location.trim(),
      capacity: form.capacity,
      openStart: form.openStart,
      openEnd: form.openEnd,
      description: form.description.trim(),
      imageUrl: form.imageUrl,
      status: form.status,
    }
    if (editingId.value) {
      await updateLab(editingId.value, payload)
      ElMessage.success('实验室已更新')
    } else {
      await createLab(payload)
      ElMessage.success('实验室已新增')
    }
    dialogVisible.value = false
    await loadRows()
  } catch (error) {
    ElMessage.error(error?.message || '保存实验室失败')
  } finally {
    submitting.value = false
  }
}

async function handleUpload(options) {
  const file = options.file
  if (!['image/jpeg', 'image/png'].includes(file.type)) {
    ElMessage.warning('仅支持 JPG 或 PNG 图片')
    options.onError?.(new Error('仅支持 JPG 或 PNG 图片'))
    return
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过 2MB')
    options.onError?.(new Error('图片大小不能超过 2MB'))
    return
  }
  uploading.value = true
  try {
    const result = await uploadLabImage(file)
    form.imageUrl = result.url
    ElMessage.success('封面图片上传成功')
    options.onSuccess?.(result)
  } catch (error) {
    ElMessage.error(error?.message || '图片上传失败')
    options.onError?.(error)
  } finally {
    uploading.value = false
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除实验室“${row.name}”吗？有预约或设备时将无法删除。`, '删除实验室', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await deleteLab(row.id)
    ElMessage.success('实验室已删除')
    await loadRows()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.message || '删除实验室失败')
    }
  }
}

onMounted(loadRows)
</script>

<template>
  <div>
    <PageHeader
      eyebrow="ADMIN"
      title="实验室管理"
      description="维护实验室基本信息、开放时段、容量与状态。"
    >
      <template #actions>
        <el-button type="primary" @click="openCreate">新增实验室</el-button>
        <el-button @click="loadRows">刷新</el-button>
      </template>
    </PageHeader>

    <div class="content-card">
      <div class="filter-row">
        <el-input
          v-model="filters.keyword"
          class="filter-keyword"
          placeholder="搜索编号、名称或位置"
          clearable
          @keyup.enter="search"
        />
        <el-select v-model="filters.status" placeholder="状态" clearable>
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="resetFilters">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="rows" row-key="id" empty-text="暂无实验室">
        <el-table-column label="封面" width="82">
          <template #default="{ row }">
            <el-image
              v-if="row.imageUrl"
              :src="row.imageUrl"
              fit="cover"
              class="lab-table-cover"
              :preview-src-list="[row.imageUrl]"
              preview-teleported
            />
            <span v-else class="muted-text">无</span>
          </template>
        </el-table-column>
        <el-table-column prop="code" label="编号" width="110" />
        <el-table-column prop="name" label="实验室名称" min-width="160" />
        <el-table-column prop="location" label="位置" min-width="140" />
        <el-table-column prop="capacity" label="容量" width="76" />
        <el-table-column label="开放时间" min-width="130">
          <template #default="{ row }">{{ row.openStart }} - {{ row.openEnd }}</template>
        </el-table-column>
        <el-table-column label="状态" width="96">
          <template #default="{ row }">
            <StatusTag :status="row.status" :text="row.statusText" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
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

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="实验室编号" prop="code">
          <el-input v-model="form.code" maxlength="50" placeholder="例如 LAB-301" />
        </el-form-item>
        <el-form-item label="实验室名称" prop="name">
          <el-input v-model="form.name" maxlength="100" placeholder="例如 计算机实验室" />
        </el-form-item>
        <el-form-item label="位置" prop="location">
          <el-input v-model="form.location" maxlength="100" placeholder="例如 一号教学楼 301" />
        </el-form-item>
        <el-form-item label="可容纳人数" prop="capacity">
          <el-input-number v-model="form.capacity" :min="1" :max="500" controls-position="right" />
        </el-form-item>
        <el-form-item label="开放时间" required>
          <div style="display: flex; align-items: center; gap: 10px">
            <el-time-select
              v-model="form.openStart"
              start="06:00"
              end="23:00"
              step="00:30"
              placeholder="开始"
              style="width: 130px"
            />
            <span>至</span>
            <el-time-select
              v-model="form.openEnd"
              start="06:00"
              end="23:00"
              step="00:30"
              placeholder="结束"
              style="width: 130px"
            />
          </div>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" style="width: 100%">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="简介" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            placeholder="选填，介绍实验室研究方向与主要设备"
          />
        </el-form-item>
        <el-form-item label="封面图片">
          <div class="lab-upload-row">
            <el-upload
              accept=".jpg,.jpeg,.png,image/jpeg,image/png"
              :show-file-list="false"
              :disabled="uploading"
              :http-request="handleUpload"
            >
              <el-button type="primary" plain :loading="uploading">
                {{ form.imageUrl ? '更换图片' : '上传图片' }}
              </el-button>
            </el-upload>
            <span class="muted-text">JPG / PNG，最大 2MB；上传后可预览</span>
          </div>
          <div v-if="form.imageUrl" class="lab-image-preview">
            <el-image :src="form.imageUrl" fit="cover" :preview-src-list="[form.imageUrl]" preview-teleported />
            <el-button link type="danger" @click="form.imageUrl = ''">移除封面</el-button>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
