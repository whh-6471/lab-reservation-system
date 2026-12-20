import { createRouter, createWebHistory } from 'vue-router'
import AppLayout from '@/layouts/AppLayout.vue'
import { useAuthStore } from '@/stores/auth'
import { homeForRole } from '@/utils/roles'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { title: '登录', guestOnly: true },
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('@/views/RegisterView.vue'),
    meta: { title: '注册', guestOnly: true },
  },
  {
    path: '/',
    component: AppLayout,
    meta: { requiresAuth: true },
    children: [
      {
        path: 'my-items',
        name: 'my-items',
        component: () => import('@/views/MyItemsView.vue'),
        meta: { title: '我的商品', requiresAuth: true, roles: ['student'] },
      },
      {
        path: 'my-orders',
        name: 'my-orders',
        component: () => import('@/views/MyOrdersView.vue'),
        meta: { title: '我的订单', requiresAuth: true, roles: ['student'] },
      },
      {
        path: 'item-review',
        name: 'item-review',
        component: () => import('@/views/ItemReviewView.vue'),
        meta: { title: '商品审核', requiresAuth: true, roles: ['admin', 'super_admin'] },
      },
      {
        path: 'user-management',
        name: 'user-management',
        component: () => import('@/views/UserManagementView.vue'),
        meta: { title: '用户管理', requiresAuth: true, roles: ['admin', 'super_admin'] },
      },
      {
        path: 'permissions',
        name: 'permissions',
        component: () => import('@/views/PermissionConfigView.vue'),
        meta: { title: '权限配置', requiresAuth: true, roles: ['super_admin'] },
      },
      {
        path: '403',
        name: 'forbidden',
        component: () => import('@/views/ForbiddenView.vue'),
        meta: { title: '无权访问', requiresAuth: true },
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/',
  },
]

const router = createRouter({
  // 与 Vite 的 base 保持一致，刷新 /app/xxx 时由后端 SpaForwardController 回退到 /app/index.html
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

router.beforeEach((to) => {
  const auth = useAuthStore()

  if (to.meta.requiresAuth && !auth.isAuthenticated) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  if (to.meta.guestOnly && auth.isAuthenticated) {
    return homeForRole(auth.role)
  }

  if (Array.isArray(to.meta.roles) && to.meta.roles.length > 0) {
    if (!auth.isAuthenticated) {
      return { name: 'login', query: { redirect: to.fullPath } }
    }
    if (!to.meta.roles.includes(auth.role)) {
      return { name: 'forbidden' }
    }
  }

  if (to.path === '/' && auth.isAuthenticated) {
    return homeForRole(auth.role)
  }

  return true
})

router.afterEach((to) => {
  const title = to.meta.title ? `${to.meta.title} · 校园交易平台` : '校园交易平台'
  document.title = title
})

export default router
