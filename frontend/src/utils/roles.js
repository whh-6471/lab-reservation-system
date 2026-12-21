export const ROLE_LABELS = Object.freeze({
  student: '学生',
  teacher: '教师',
  admin: '管理员',
})

/**
 * 将后端的 STUDENT / TEACHER / ADMIN 等角色统一成前端使用的值。
 */
export function normalizeRole(role) {
  if (!role) {
    return ''
  }
  const raw = String(role).trim().toLowerCase().replace(/^role_/, '')
  return raw.replace(/[-\s]+/g, '_')
}

export function roleLabel(role) {
  const normalized = normalizeRole(role)
  return ROLE_LABELS[normalized] || '未知角色'
}

/** 三个角色各自的业务首页 */
export function homeForRole(role) {
  switch (normalizeRole(role)) {
    case 'student':
      return '/labs'
    case 'teacher':
      return '/teacher/audits'
    case 'admin':
      return '/admin/dashboard'
    default:
      return '/403'
  }
}

export function roleHasHome(role) {
  return ['student', 'teacher', 'admin'].includes(normalizeRole(role))
}
