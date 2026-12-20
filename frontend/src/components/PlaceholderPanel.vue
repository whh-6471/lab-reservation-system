<script setup>
import { useAuthStore } from '@/stores/auth'

defineProps({
  title: {
    type: String,
    required: true,
  },
  description: {
    type: String,
    default: '',
  },
  emptyText: {
    type: String,
    default: '暂无数据',
  },
  hint: {
    type: String,
    default: '',
  },
})

const auth = useAuthStore()
</script>

<template>
  <section class="page-card">
    <header class="page-header">
      <div>
        <p class="page-eyebrow">校园交易平台</p>
        <h1 class="page-title">{{ title }}</h1>
        <p v-if="description" class="page-description">{{ description }}</p>
      </div>
      <el-tag effect="plain" round>{{ auth.roleText }}</el-tag>
    </header>

    <div class="placeholder-panel">
      <el-empty :description="emptyText" :image-size="112" />
      <p v-if="hint" class="placeholder-hint">{{ hint }}</p>
    </div>
  </section>
</template>
