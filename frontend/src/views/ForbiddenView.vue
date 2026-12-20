<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { homeForRole, roleHasHome } from '@/utils/roles'

const router = useRouter()
const auth = useAuthStore()
const canGoHome = computed(() => roleHasHome(auth.role))

function goHome() {
  router.replace(homeForRole(auth.role))
}

function logout() {
  auth.logout()
  router.replace({ name: 'login' })
}
</script>

<template>
  <section class="page-card forbidden-card">
    <el-result
      icon="warning"
      title="403"
      :sub-title="`当前账号（${auth.roleText}）没有访问该页面的权限`"
    >
      <template #extra>
        <el-button v-if="canGoHome" type="primary" @click="goHome">返回首页</el-button>
        <el-button v-else type="primary" @click="logout">退出登录</el-button>
        <el-button v-if="canGoHome" @click="logout">切换账号</el-button>
      </template>
    </el-result>
  </section>
</template>
