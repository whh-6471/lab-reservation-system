<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createUser,
  deleteUser,
  fetchUsers,
  toggleUserStatus,
  updateUser,
} from '@/api/admin'
import { useAuthStore } from '@/stores/auth'
import PageHeader from '@/components/PageHeader.vue'
import StatusTag from '@/components/StatusTag.vue'

const auth = useAuthStore()
const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(0)
const pageSize = 10
const dialogVisible = ref(false)
const dialogTitle = ref('新增用户')
const editingId = ref(null)
const submitting = ref(false)
const formRef = ref()
const filters = reactive({ role: '', keyword: '', status: '' })

const roleOptions = [
  { label: '学生', value: 'STUDENT' },
  { label: '教师', value: 'TEACHER' },
  { label: '管理员', value: 'ADMIN' },
]

const form = reactive({
  username: '',
  realName: '',
  role: 'STUDENT',
  studentNo: '',
  department: '',
  phone: '',
  email: '',
  password: '',
})

const currentUserId = computed(() => auth.user?.id)

function validatePassword(rule, value, callback) {
  if (!editingId.value) {
    if (!value) {
      callback(new Error('新增用户必须设置登录密码'))
      return
    }
    if (value.length < 6) {
      callback(new Error('密码至少 6 位'))
      return
    }
  } else if (value && value.length < 6) {
    callback(new Error('密码至少 6 位'))
    return
  }
  callback()
}

const rules = {
  username: [
    { required: true, message: '请输入登录账号', trigger: 'blur' },
    { min: 3, max: 20, message: '账号长度需为 3-20 个字符', trigger: 'blur' },
  ],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  password: [{ validator: validatePassword, trigger: ['blur', 'change'] }],
}

async function loadRows() {
  loading.value = true
  try {
    const params = { page: page.value }
    if (filters.role) params.role = filters.role
    if (filters.keyword.trim()) params.keyword = filters.keyword.trim()
    if (filters.status !== '') params.status = filters.status
    const data = await fetchUsers(params)
    rows.value = data?.list || []
    total.value = data?.total || 0
  } catch (error) {
    ElMessage.error(error?.message || '用户列表加载失败')
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 0
  loadRows()
}

function resetFilters() {
  filters.role = ''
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
    username: '',
    realName: '',
    role: 'STUDENT',
    studentNo: '',
    department: '',
    phone: '',
    email: '',
    password: '',
  })
  formRef.value?.clearValidate()
}

function openCreate() {
  editingId.value = null
  dialogTitle.value = '新增用户'
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  dialogTitle.value = '编辑用户'
  Object.assign(form, {
    username: row.username,
    realName: row.realName,
    role: row.role,
    studentNo: row.studentNo || '',
    department: row.department || '',
    phone: row.phone || '',
    email: row.email || '',
    password: '',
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
      username: form.username.trim(),
      realName: form.realName.trim(),
      role: form.role,
      studentNo: form.studentNo.trim(),
      department: form.department.trim(),
      phone: form.phone.trim(),
      email: form.email.trim(),
    }
    if (form.password) {
      payload.password = form.password
    }
    if (editingId.value) {
      await updateUser(editingId.value, payload)
      ElMessage.success('用户信息已更新')
    } else {
      await createUser(payload)
      ElMessage.success('用户已新增')
    }
    dialogVisible.value = false
    await loadRows()
  } catch (error) {
    ElMessage.error(error?.message || '保存用户失败')
  } finally {
    submitting.value = false
  }
}

async function toggle(row) {
  const action = row.status === 1 ? '禁用' : '启用'
  try {
    await ElMessageBox.confirm(`确定${action}用户“${row.realName}”吗？`, `${action}用户`, {
      confirmButtonText: `确认${action}`,
      cancelButtonText: '取消',
      type: 'warning',
    })
    await toggleUserStatus(row.id)
    ElMessage.success(`用户已${action}`)
    await loadRows()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.message || `${action}用户失败`)
    }
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除用户“${row.realName}”吗？有预约记录的用户不能删除。`, '删除用户', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await deleteUser(row.id)
    ElMessage.success('用户已删除')
    await loadRows()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.message || '删除用户失败')
    }
  }
}

onMounted(loadRows)
</script>

<template>
  <div>
    <PageHeader
      eyebrow="ADMIN"
      title="用户管理"
      description="维护学生、教师和管理员账号，管理角色与账号状态。"
    >
      <template #actions>
        <el-button type="primary" @click="openCreate">新增用户</el-button>
        <el-button @click="loadRows">刷新</el-button>
      </template>
    </PageHeader>

    <div class="content-card">
      <div class="filter-row">
        <el-input
          v-model="filters.keyword"
          class="filter-keyword"
          placeholder="搜索账号、姓名或学号"
          clearable
          @keyup.enter="search"
        />
        <el-select v-model="filters.role" placeholder="角色" clearable>
          <el-option v-for="item in roleOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-select v-model="filters.status" placeholder="状态" clearable>
          <el-option label="启用" :value="1" />
          <el-option label="禁用" :value="0" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="resetFilters">重置</el-button>
      </div>

      <el-table v-loading="loading" :data="rows" row-key="id" empty-text="暂无用户">
        <el-table-column prop="username" label="账号" width="120" />
        <el-table-column prop="realName" label="姓名" width="110" />
        <el-table-column prop="roleText" label="角色" width="90" />
        <el-table-column prop="studentNo" label="学号 / 工号" width="120" />
        <el-table-column prop="department" label="院系" min-width="160" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <StatusTag :status="row.status" :text="row.status === 1 ? '启用' : '禁用'" />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="150" />
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button
              link
              :type="row.status === 1 ? 'warning' : 'success'"
              :disabled="row.id === currentUserId"
              @click="toggle(row)"
            >
              {{ row.status === 1 ? '禁用' : '启用' }}
            </el-button>
            <el-button link type="danger" :disabled="row.id === currentUserId" @click="remove(row)">
              删除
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

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="登录账号" prop="username">
          <el-input v-model="form.username" maxlength="20" placeholder="3-20 个字符" />
        </el-form-item>
        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="form.realName" maxlength="50" placeholder="请输入真实姓名" />
        </el-form-item>
        <el-form-item label="角色" prop="role">
          <el-select v-model="form.role" style="width: 100%">
            <el-option v-for="item in roleOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="学号 / 工号">
          <el-input v-model="form.studentNo" maxlength="50" placeholder="学生填学号，教师填工号" />
        </el-form-item>
        <el-form-item label="院系">
          <el-input v-model="form.department" maxlength="100" placeholder="选填" />
        </el-form-item>
        <el-form-item label="手机">
          <el-input v-model="form.phone" maxlength="20" placeholder="选填" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" maxlength="100" placeholder="选填" />
        </el-form-item>
        <el-form-item label="登录密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            :placeholder="editingId ? '留空表示不修改密码' : '至少 6 位'"
            autocomplete="new-password"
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
