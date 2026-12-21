<script setup>
import { computed } from 'vue'

const props = defineProps({
  status: { type: [String, Number], default: '' },
  text: { type: String, default: '' },
})

const typeMap = {
  PENDING: 'warning',
  APPROVED: 'success',
  REJECTED: 'danger',
  CANCELLED: 'info',
  EXPIRED: 'info',
  AVAILABLE: 'success',
  MAINTENANCE: 'warning',
  CLOSED: 'info',
  NORMAL: 'success',
  REPAIRING: 'warning',
  SCRAPPED: 'info',
  FREE: 'success',
  IN_USE: 'warning',
  1: 'success',
  0: 'info',
}

const type = computed(() => typeMap[props.status] || 'info')
</script>

<template>
  <el-tag :type="type" effect="light" round>{{ text || status }}</el-tag>
</template>
