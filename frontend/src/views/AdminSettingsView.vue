<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchConfig } from '@/api/reservation'
import { updateConfig } from '@/api/admin'
import PageHeader from '@/components/PageHeader.vue'

const loading = ref(true)
const submitting = ref(false)
const formRef = ref()
const form = reactive({
  maxDurationHours: 4,
  advanceDays: 7,
  bookingRules: '',
  autoApproveEnabled: false,
})

const rules = {
  maxDurationHours: [{ required: true, message: '请输入最长预约时长', trigger: 'change' }],
  advanceDays: [{ required: true, message: '请输入最多提前预约天数', trigger: 'change' }],
  bookingRules: [{ required: true, message: '请输入预约规则说明', trigger: 'blur' }],
}

async function loadConfig() {
  loading.value = true
  try {
    const data = await fetchConfig()
    Object.assign(form, {
      maxDurationHours: data?.maxDurationHours ?? 4,
      advanceDays: data?.advanceDays ?? 7,
      bookingRules: data?.bookingRules || '',
      autoApproveEnabled: Boolean(data?.autoApproveEnabled),
    })
  } catch (error) {
    ElMessage.error(error?.message || '规则配置加载失败')
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await updateConfig({
      maxDurationHours: form.maxDurationHours,
      advanceDays: form.advanceDays,
      bookingRules: form.bookingRules.trim(),
      autoApproveEnabled: form.autoApproveEnabled,
    })
    ElMessage.success('预约规则已保存')
  } catch (error) {
    ElMessage.error(error?.message || '保存规则失败')
  } finally {
    submitting.value = false
  }
}

onMounted(loadConfig)
</script>

<template>
  <div>
    <PageHeader
      eyebrow="ADMIN"
      title="规则配置"
      description="配置预约时长、提前天数、规则说明与自动审批开关。"
    >
      <template #actions>
        <el-button @click="loadConfig">重新加载</el-button>
      </template>
    </PageHeader>

    <div v-loading="loading" class="content-card" style="max-width: 820px">
      <el-alert
        class="hint-card"
        type="info"
        :closable="false"
        title="保存后立即对学生提交的新预约生效；已提交的预约不受影响。开启自动审批后，通过全部业务校验的学生预约会直接通过并写入“系统自动审批”记录。"
      />
      <el-form ref="formRef" :model="form" :rules="rules" label-width="160px" label-position="right">
        <el-form-item label="单次最长预约时长" prop="maxDurationHours">
          <el-input-number v-model="form.maxDurationHours" :min="1" :max="12" controls-position="right" />
          <span class="muted-text" style="margin-left: 10px">小时</span>
        </el-form-item>
        <el-form-item label="最多提前预约天数" prop="advanceDays">
          <el-input-number v-model="form.advanceDays" :min="1" :max="30" controls-position="right" />
          <span class="muted-text" style="margin-left: 10px">天</span>
        </el-form-item>
        <el-form-item label="自动审批">
          <el-switch v-model="form.autoApproveEnabled" active-text="开启" inactive-text="关闭" />
          <span class="muted-text" style="margin-left: 12px">
            开启后，学生预约通过容量、时段、冲突等校验即自动通过；仍可随时关闭。
          </span>
        </el-form-item>
        <el-form-item label="预约规则说明" prop="bookingRules">
          <el-input
            v-model="form.bookingRules"
            type="textarea"
            :rows="10"
            maxlength="2000"
            show-word-limit
            placeholder="请填写预约规则说明"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="submit">保存规则</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>
