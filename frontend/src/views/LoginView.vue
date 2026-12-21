<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { homeForRole } from '@/utils/roles'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const formRef = ref()
const loading = ref(false)

const form = reactive({
  studentNo: typeof route.query.studentNo === 'string' ? route.query.studentNo : '',
  password: '',
})

const rules = {
  studentNo: [{ required: true, message: '请输入学号、工号或管理员编号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

async function handleSubmit() {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }

  loading.value = true
  try {
    await auth.login({
      studentNo: form.studentNo.trim(),
      password: form.password,
    })
    ElMessage.success('登录成功')

    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    const target =
      redirect.startsWith('/') && !redirect.startsWith('//') ? redirect : homeForRole(auth.role)
    await router.replace(target)
  } catch (error) {
    ElMessage.error(error?.message || '登录失败，请稍后重试')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-orb auth-orb-one"></div>
    <div class="auth-orb auth-orb-two"></div>

    <section class="auth-card">
      <div class="auth-brand">
        <span class="brand-mark">实</span>
        <div class="auth-brand-copy">
          <strong>高校实验室预约管理系统</strong>
          <span>实验教学资源预约与审核</span>
        </div>
      </div>

      <div class="auth-heading">
        <h1>欢迎回来</h1>
        <p>使用学号、工号或管理员编号登录</p>
      </div>

      <el-form
        ref="formRef"
        class="auth-form"
        :model="form"
        :rules="rules"
        label-position="top"
        size="large"
        @keyup.enter="handleSubmit"
      >
        <el-form-item label="学号 / 工号 / 管理员编号" prop="studentNo">
          <el-input
            v-model="form.studentNo"
            placeholder="例如 A0001、T001、2023001"
            maxlength="20"
            autocomplete="username"
            clearable
          />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            autocomplete="current-password"
            show-password
          />
        </el-form-item>

        <el-button
          class="auth-submit"
          type="primary"
          size="large"
          :loading="loading"
          @click="handleSubmit"
        >
          登录
        </el-button>
      </el-form>

      <div class="demo-accounts">
        <strong>演示账号：</strong>
        管理员编号 A0001 · 教师工号 T001 · 学生学号 2023001<br />
        以上账号初始密码均为 <strong>123456</strong>（仅用于教学演示）
      </div>

      <p class="auth-switch">
        还没有账号？
        <router-link to="/register">立即注册</router-link>
      </p>
    </section>
  </div>
</template>
