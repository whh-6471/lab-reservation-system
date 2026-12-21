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
        path: '',
        name: 'home',
        redirect: () => homeForRole(useAuthStore().role),
      },
      {
        path: 'labs',
        name: 'labs',
        component: () => import('@/views/LabListView.vue'),
        meta: { title: '实验室预约', requiresAuth: true, roles: ['student'] },
      },
      {
        path: 'labs/:id',
        name: 'lab-detail',
        component: () => import('@/views/LabDetailView.vue'),
        meta: { title: '实验室详情', requiresAuth: true, roles: ['student'] },
      },
      {
        path: 'reservations/new',
        name: 'reservation-create',
        component: () => import('@/views/ReservationCreateView.vue'),
        meta: { title: '提交预约', requiresAuth: true, roles: ['student'] },
      },
      {
        path: 'my-reservations',
        name: 'my-reservations',
        component: () => import('@/views/MyReservationsView.vue'),
        meta: { title: '我的预约', requiresAuth: true, roles: ['student'] },
      },
      {
        path: 'teacher/audits',
        name: 'teacher-audits',
        component: () => import('@/views/TeacherAuditsView.vue'),
        meta: { title: '预约审核', requiresAuth: true, roles: ['teacher'] },
      },
      {
        path: 'teacher/reservations',
        name: 'teacher-reservations',
        component: () => import('@/views/TeacherReservationsView.vue'),
        meta: { title: '全部预约', requiresAuth: true, roles: ['teacher'] },
      },
      {
        path: 'admin/dashboard',
        name: 'admin-dashboard',
        component: () => import('@/views/AdminDashboardView.vue'),
        meta: { title: '数据看板', requiresAuth: true, roles: ['admin'] },
      },
      {
        path: 'admin/reservations',
        name: 'admin-reservations',
        component: () => import('@/views/AdminReservationsView.vue'),
        meta: { title: '预约管理', requiresAuth: true, roles: ['admin'] },
      },
      {
        path: 'admin/labs',
        name: 'admin-labs',
        component: () => import('@/views/AdminLabsView.vue'),
        meta: { title: '实验室管理', requiresAuth: true, roles: ['admin'] },
      },
      {
        path: 'admin/equipment',
        name: 'admin-equipment',
        component: () => import('@/views/AdminEquipmentView.vue'),
        meta: { title: '设备台账', requiresAuth: true, roles: ['admin'] },
      },
      {
        path: 'admin/classrooms',
        name: 'admin-classrooms',
        component: () => import('@/views/AdminClassroomsView.vue'),
        meta: { title: '教室管理', requiresAuth: true, roles: ['admin'] },
      },
      {
        path: 'admin/announcements',
        name: 'admin-announcements',
        component: () => import('@/views/AdminAnnouncementsView.vue'),
        meta: { title: '公告管理', requiresAuth: true, roles: ['admin'] },
      },
      {
        path: 'admin/settings',
        name: 'admin-settings',
        component: () => import('@/views/AdminSettingsView.vue'),
        meta: { title: '规则配置', requiresAuth: true, roles: ['admin'] },
      },
      {
        path: 'admin/users',
        name: 'admin-users',
        component: () => import('@/views/AdminUsersView.vue'),
        meta: { title: '用户管理', requiresAuth: true, roles: ['admin'] },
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

  return true
})

router.afterEach((to) => {
  const title = to.meta.title ? `${to.meta.title} · 高校实验室预约管理系统` : '高校实验室预约管理系统'
  document.title = title
})

export default router
