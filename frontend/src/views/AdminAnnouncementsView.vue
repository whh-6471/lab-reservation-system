<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createAnnouncement,
  deleteAnnouncement,
  fetchAnnouncementPage,
  updateAnnouncement,
} from '@/api/admin'
import PageHeader from '@/components/PageHeader.vue'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(0)
const pageSize = 10
const dialogVisible = ref(false)
const dialogTitle = ref('发布公告')
const editingId = ref(null)
const submitting = ref(false)
const formRef = ref()
const form = reactive({ title: '', content: '' })

const rules = {
  title: [{ required: true, message: '请输入公告标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入公告内容', trigger: 'blur' }],
}

async function loadRows() {
  loading.value = true
  try {
    const data = await fetchAnnouncementPage({ page: page.value })
    rows.value = data?.list || []
    total.value = data?.total || 0
  } catch (error) {
    ElMessage.error(error?.message || '公告列表加载失败')
  } finally {
    loading.value = false
  }
}

function onPageChange(nextPage) {
  page.value = nextPage - 1
  loadRows()
}

function resetForm() {
  form.title = ''
  form.content = ''
  formRef.value?.clearValidate()
}

function openCreate() {
  editingId.value = null
  dialogTitle.value = '发布公告'
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  dialogTitle.value = '编辑公告'
  form.title = row.title
  form.content = row.content
  formRef.value?.clearValidate()
  dialogVisible.value = true
}

async function submit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const payload = { title: form.title.trim(), content: form.content.trim() }
    if (editingId.value) {
      await updateAnnouncement(editingId.value, payload)
      ElMessage.success('公告已更新')
    } else {
      await createAnnouncement(payload)
      ElMessage.success('公告已发布')
    }
    dialogVisible.value = false
    await loadRows()
  } catch (error) {
    ElMessage.error(error?.message || '保存公告失败')
  } finally {
    submitting.value = false
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除公告“${row.title}”吗？`, '删除公告', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await deleteAnnouncement(row.id)
    ElMessage.success('公告已删除')
    await loadRows()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.message || '删除公告失败')
    }
  }
}

onMounted(loadRows)
</script>

<template>
  <div>
    <PageHeader
      eyebrow="ADMIN"
      title="公告管理"
      description="发布系统公告，向学生和教师传达实验室开放与预约通知。"
    >
      <template #actions>
        <el-button type="primary" @click="openCreate">发布公告</el-button>
        <el-button @click="loadRows">刷新</el-button>
      </template>
    </PageHeader>

    <div class="content-card">
      <el-table v-loading="loading" :data="rows" row-key="id" empty-text="暂无公告">
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
        <el-table-column prop="content" label="内容" min-width="300" show-overflow-tooltip />
        <el-table-column prop="publisher" label="发布人" width="100" />
        <el-table-column prop="createTime" label="发布时间" width="150" />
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
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" maxlength="100" show-word-limit placeholder="请输入公告标题" />
        </el-form-item>
        <el-form-item label="内容" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="6"
            maxlength="1000"
            show-word-limit
            placeholder="请输入公告内容"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
