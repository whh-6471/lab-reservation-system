<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { homeForRole, roleHasHome } from '@/utils/roles'
import AiAssistantDrawer from '@/components/AiAssistantDrawer.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const menuByRole = {
  student: [
    { label: '实验室预约', path: '/labs' },
    { label: '我的预约', path: '/my-reservations' },
  ],
  teacher: [
    { label: '待审核', path: '/teacher/audits' },
    { label: '全部预约', path: '/teacher/reservations' },
  ],
  admin: [
    { label: '数据看板', path: '/admin/dashboard' },
    { label: '预约管理', path: '/admin/reservations' },
    { label: '实验室管理', path: '/admin/labs' },
    { label: '设备台账', path: '/admin/equipment' },
    { label: '教室管理', path: '/admin/classrooms' },
    { label: '公告管理', path: '/admin/announcements' },
    { label: '规则配置', path: '/admin/settings' },
    { label: '用户管理', path: '/admin/users' },
  ],
}

const menus = computed(() => menuByRole[auth.role] || [])

const activeMenu = computed(() => {
  const path = route.path
  if (path === '/reservations/new' || path.startsWith('/labs')) {
    return '/labs'
  }
  return menus.value.find((menu) => path === menu.path || path.startsWith(`${menu.path}/`))?.path || path
})

function goHome() {
  router.push(roleHasHome(auth.role) ? homeForRole(auth.role) : '/403')
}

function handleLogout() {
  auth.logout()
  ElMessage.success('已退出登录')
  router.replace({ name: 'login' })
}
</script>

<template>
  <el-container class="app-shell">
    <el-header class="app-header">
      <div class="header-inner">
        <button class="brand" type="button" aria-label="返回首页" @click="goHome">
          <span class="brand-mark">实</span>
          <span class="brand-copy">
            <strong>高校实验室预约管理系统</strong>
            <small>实验教学资源预约与审核</small>
          </span>
        </button>

        <el-menu
          v-if="menus.length > 0"
          mode="horizontal"
          :default-active="activeMenu"
          :ellipsis="false"
          router
          class="top-menu"
        >
          <el-menu-item v-for="menu in menus" :key="menu.path" :index="menu.path">
            {{ menu.label }}
          </el-menu-item>
        </el-menu>

        <div class="header-user">
          <el-tag effect="plain" round>{{ auth.roleText }}</el-tag>
          <span class="user-name" :title="auth.displayName">{{ auth.displayName }}</span>
          <el-button link type="primary" @click="handleLogout">退出登录</el-button>
        </div>
      </div>
    </el-header>

    <el-main class="app-main">
      <router-view />
    </el-main>

    <AiAssistantDrawer />
  </el-container>
</template>
