<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { homeForRole, roleHasHome } from '@/utils/roles'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const allMenus = [
  { label: '我的商品', path: '/my-items', roles: ['student'] },
  { label: '我的订单', path: '/my-orders', roles: ['student'] },
  { label: '商品审核', path: '/item-review', roles: ['admin', 'super_admin'] },
  { label: '用户管理', path: '/user-management', roles: ['admin', 'super_admin'] },
  { label: '权限配置', path: '/permissions', roles: ['super_admin'] },
]

const menus = computed(() => allMenus.filter((menu) => menu.roles.includes(auth.role)))
const activePath = computed(() => route.path)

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
          <span class="brand-mark">校</span>
          <span class="brand-copy">
            <strong>校园交易平台</strong>
            <small>校园闲置流转</small>
          </span>
        </button>

        <el-menu
          v-if="menus.length > 0"
          mode="horizontal"
          :default-active="activePath"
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
  </el-container>
</template>
