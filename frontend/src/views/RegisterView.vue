<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { register as registerRequest } from '@/api/auth'

const router = useRouter()
const formRef = ref()
const loading = ref(false)

const form = reactive({
  studentNo: '',
  nickname: '',
  password: '',
  confirmPassword: '',
})

function validatePassword(rule, value, callback) {
  if (!value) {
    callback(new Error('请输入密码'))
    return
  }
  if (value.length < 8) {
    callback(new Error('密码长度至少为 8 位'))
    return
  }
  if (!/[A-Za-z]/.test(value) || !/\d/.test(value)) {
    callback(new Error('密码至少 8 位，且必须同时包含字母和数字'))
    return
  }
  callback()
}

function validateConfirmPassword(rule, value, callback) {
  if (!value) {
    callback(new Error('请再次输入密码'))
    return
  }
  if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
    return
  }
  callback()
}

const rules = {
  studentNo: [
    { required: true, message: '请输入学号', trigger: 'blur' },
    { pattern: /^\d{7,12}$/, message: '学号必须为 7-12 位数字', trigger: ['blur', 'change'] },
  ],
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { min: 2, max: 20, message: '昵称长度需为 2-20 个字', trigger: ['blur', 'change'] },
  ],
  password: [{ required: true, validator: validatePassword, trigger: ['blur', 'change'] }],
  confirmPassword: [
    { required: true, validator: validateConfirmPassword, trigger: ['blur', 'change'] },
  ],
}

function handlePasswordInput() {
  if (form.confirmPassword) {
    formRef.value?.validateField('confirmPassword').catch(() => {})
  }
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
    await registerRequest({
      studentNo: form.studentNo.trim(),
      nickname: form.nickname.trim(),
      password: form.password,
    })
    ElMessage.success('注册成功，请登录')
    await router.replace({ name: 'login', query: { studentNo: form.studentNo.trim() } })
  } catch (error) {
    ElMessage.error(error?.message || '注册失败，请稍后重试')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-orb auth-orb-one"></div>
    <div class="auth-orb auth-orb-two"></div>

    <section class="auth-card auth-card-wide">
      <div class="auth-brand">
        <span class="brand-mark">实</span>
        <div class="auth-brand-copy">
          <strong>高校实验室预约管理系统</strong>
          <span>实验教学资源预约与审核</span>
        </div>
      </div>

      <div class="auth-heading">
        <h1>学生注册</h1>
        <p>注册后即可浏览实验室并提交预约申请</p>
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
        <el-form-item label="学号" prop="studentNo">
          <el-input
            v-model="form.studentNo"
            placeholder="请输入 7-12 位学号"
            maxlength="12"
            autocomplete="username"
            clearable
          />
        </el-form-item>

        <el-form-item label="昵称" prop="nickname">
          <el-input
            v-model="form.nickname"
            placeholder="请输入 2-20 个字"
            maxlength="20"
            show-word-limit
            clearable
          />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="至少 8 位，同时包含字母和数字"
            autocomplete="new-password"
            show-password
            @input="handlePasswordInput"
          />
        </el-form-item>

        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="form.confirmPassword"
            type="password"
            placeholder="请再次输入密码"
            autocomplete="new-password"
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
          注册
        </el-button>
      </el-form>

      <p class="auth-switch">
        已经有账号？
        <router-link to="/login">返回登录</router-link>
      </p>
    </section>
  </div>
</template>
