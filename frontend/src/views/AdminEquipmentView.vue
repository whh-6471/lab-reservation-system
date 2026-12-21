<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createEquipment,
  deleteEquipment,
  fetchEquipmentCategories,
  fetchEquipments,
  updateEquipment,
} from '@/api/resource'
import { fetchLabs } from '@/api/lab'
import PageHeader from '@/components/PageHeader.vue'
import StatusTag from '@/components/StatusTag.vue'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(0)
const pageSize = 10
const labs = ref([])
const categories = ref([])
const dialogVisible = ref(false)
const dialogTitle = ref('新增设备')
const editingId = ref(null)
const submitting = ref(false)
const formRef = ref()

const filters = reactive({ keyword: '', labId: null, category: '', status: '' })

const statusOptions = [
  { label: '正常', value: 'NORMAL' },
  { label: '维修中', value: 'REPAIRING' },
  { label: '已报废', value: 'SCRAPPED' },
]

const form = reactive({
  labId: null,
  name: '',
  code: '',
  model: '',
  category: '',
  purchaseDate: '',
  status: 'NORMAL',
  quantity: 1,
  remark: '',
})

const rules = {
  labId: [{ required: true, message: '请选择所属实验室', trigger: 'change' }],
  name: [{ required: true, message: '请输入设备名称', trigger: 'blur' }],
  code: [{ required: true, message: '请输入设备编号', trigger: 'blur' }],
  status: [{ required: true, message: '请选择设备状态', trigger: 'change' }],
  quantity: [{ required: true, message: '请输入设备数量', trigger: 'change' }],
}

async function loadRows() {
  loading.value = true
  try {
    const params = { page: page.value, size: pageSize }
    if (filters.keyword.trim()) params.keyword = filters.keyword.trim()
    if (filters.labId) params.labId = filters.labId
    if (filters.category) params.category = filters.category
    if (filters.status) params.status = filters.status
    const data = await fetchEquipments(params)
    rows.value = data?.list || []
    total.value = data?.total || 0
  } catch (error) {
    ElMessage.error(error?.message || '设备列表加载失败')
  } finally {
    loading.value = false
  }
}

async function loadMeta() {
  try {
    const [labData, categoryData] = await Promise.all([
      fetchLabs({ page: 0, size: 100 }),
      fetchEquipmentCategories(),
    ])
    labs.value = labData?.list || []
    categories.value = categoryData || []
  } catch {
    // 元数据加载失败不阻塞主列表
  }
}

function search() {
  page.value = 0
  loadRows()
}

function resetFilters() {
  filters.keyword = ''
  filters.labId = null
  filters.category = ''
  filters.status = ''
  search()
}

function onPageChange(nextPage) {
  page.value = nextPage - 1
  loadRows()
}

function resetForm() {
  Object.assign(form, {
    labId: labs.value[0]?.id || null,
    name: '',
    code: '',
    model: '',
    category: '',
    purchaseDate: '',
    status: 'NORMAL',
    quantity: 1,
    remark: '',
  })
  formRef.value?.clearValidate()
}

function openCreate() {
  editingId.value = null
  dialogTitle.value = '新增设备'
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  dialogTitle.value = '编辑设备'
  Object.assign(form, {
    labId: row.labId,
    name: row.name,
    code: row.code,
    model: row.model || '',
    category: row.category || '',
    purchaseDate: row.purchaseDate || '',
    status: row.status,
    quantity: row.quantity,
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
      labId: form.labId,
      name: form.name.trim(),
      code: form.code.trim(),
      model: form.model.trim(),
      category: form.category.trim(),
      purchaseDate: form.purchaseDate || null,
      status: form.status,
      quantity: form.quantity,
      remark: form.remark.trim(),
    }
    if (editingId.value) {
      await updateEquipment(editingId.value, payload)
      ElMessage.success('设备已更新')
    } else {
      await createEquipment(payload)
      ElMessage.success('设备已新增')
    }
    dialogVisible.value = false
    await loadRows()
  } catch (error) {
    ElMessage.error(error?.message || '保存设备失败')
  } finally {
    submitting.value = false
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除设备“${row.name}”吗？`, '删除设备', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await deleteEquipment(row.id)
    ElMessage.success('设备已删除')
    await loadRows()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.message || '删除设备失败')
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
      title="设备台账"
      description="维护实验室设备信息、数量、采购日期与运行状态。"
    >
      <template #actions>
        <el-button type="primary" @click="openCreate">新增设备</el-button>
        <el-button @click="loadRows">刷新</el-button>
      </template>
    </PageHeader>

    <div class="content-card">
      <div class="filter-row">
        <el-input
          v-model="filters.keyword"
          class="filter-keyword"
          placeholder="搜索设备名称、编号或型号"
          clearable
          @keyup.enter="search"
        />
        <el-select v-model="filters.labId" placeholder="所属实验室" clearable filterable>
          <el-option v-for="lab in labs" :key="lab.id" :label="lab.name" :value="lab.id" />
        </el-select>
        <el-select v-model="filters.category" placeholder="设备分类" clearable filterable>
          <el-option v-for="category in categories" :key="category" :label="category" :value="category" />
        </el-select>
        <el-select v-model="filters.status" placeholder="设备状态" clearable>
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="resetFilters">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="rows" row-key="id" empty-text="暂无设备">
        <el-table-column prop="labName" label="所属实验室" min-width="130" />
        <el-table-column prop="name" label="设备名称" min-width="150" />
        <el-table-column prop="code" label="编号" width="110" />
        <el-table-column prop="category" label="分类" width="100" />
        <el-table-column prop="model" label="型号" min-width="120" />
        <el-table-column prop="quantity" label="数量" width="72" />
        <el-table-column prop="purchaseDate" label="采购日期" width="110" />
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

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="580px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="104px">
        <el-form-item label="所属实验室" prop="labId">
          <el-select v-model="form.labId" placeholder="请选择实验室" filterable style="width: 100%">
            <el-option v-for="lab in labs" :key="lab.id" :label="`${lab.name}（${lab.code}）`" :value="lab.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="设备名称" prop="name">
          <el-input v-model="form.name" maxlength="100" placeholder="例如 高性能计算服务器" />
        </el-form-item>
        <el-form-item label="设备编号" prop="code">
          <el-input v-model="form.code" maxlength="50" placeholder="例如 EQ-001" />
        </el-form-item>
        <el-form-item label="规格型号">
          <el-input v-model="form.model" maxlength="100" placeholder="选填" />
        </el-form-item>
        <el-form-item label="设备分类">
          <el-select
            v-model="form.category"
            allow-create
            filterable
            clearable
            placeholder="选择或输入分类"
            style="width: 100%"
          >
            <el-option v-for="category in categories" :key="category" :label="category" :value="category" />
          </el-select>
        </el-form-item>
        <el-form-item label="采购日期">
          <el-date-picker
            v-model="form.purchaseDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选填"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="设备数量" prop="quantity">
          <el-input-number v-model="form.quantity" :min="1" controls-position="right" />
        </el-form-item>
        <el-form-item label="设备状态" prop="status">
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
