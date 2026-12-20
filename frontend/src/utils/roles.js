export const ROLE_LABELS = Object.freeze({
  student: '学生',
  teacher: '教师',
  admin: '管理员',
  super_admin: '超级管理员',
})

/**
 * 将后端可能返回的 STUDENT / ADMIN / SUPER_ADMIN 等角色统一成前端使用的值。
 */
export function normalizeRole(role) {
  if (!role) {
    return ''
  }
  const raw = String(role).trim()
  const key = raw.toLowerCase().replace(/[-\s]+/g, '_')
  if (key === 'super_admin' || key === 'superadmin') {
    return 'super_admin'
  }
  if (key === 'student' || key === 'admin' || key === 'teacher') {
    return key
  }
  return key
}

export function roleLabel(role) {
  const normalized = normalizeRole(role)
  return ROLE_LABELS[normalized] || '未知角色'
}

export function homeForRole(role) {
  switch (normalizeRole(role)) {
    case 'student':
      return '/my-items'
    case 'admin':
      return '/item-review'
    case 'super_admin':
      return '/permissions'
    default:
      return '/403'
  }
}

export function roleHasHome(role) {
  return ['student', 'admin', 'super_admin'].includes(normalizeRole(role))
}
