import request from '@/utils/request'

function unwrap(promise) {
  return promise.then((response) => response?.data)
}

// ---------- 预约管理 ----------
export function fetchAdminReservations(params) {
  return unwrap(request.get('/api/v1/admin/reservations', { params }))
}

export function forceCancelReservation(id, reason) {
  return unwrap(request.post(`/api/v1/admin/reservations/${id}/force-cancel`, { reason }))
}

export function batchCancelReservations(ids, reason) {
  return unwrap(request.post('/api/v1/admin/reservations/batch-cancel', { ids, reason }))
}

// ---------- 数据看板 ----------
export function fetchDashboardStats() {
  return unwrap(request.get('/api/v1/admin/stats'))
}

// ---------- 用户管理 ----------
export function fetchUsers(params) {
  return unwrap(request.get('/api/v1/admin/users', { params }))
}

export function createUser(data) {
  return unwrap(request.post('/api/v1/admin/users', data))
}

export function updateUser(id, data) {
  return unwrap(request.put(`/api/v1/admin/users/${id}`, data))
}

export function toggleUserStatus(id) {
  return unwrap(request.patch(`/api/v1/admin/users/${id}/status`))
}

export function deleteUser(id) {
  return unwrap(request.delete(`/api/v1/admin/users/${id}`))
}

// ---------- 公告管理 ----------
export function fetchAnnouncementPage(params) {
  return unwrap(request.get('/api/v1/announcements', { params }))
}

export function createAnnouncement(data) {
  return unwrap(request.post('/api/v1/admin/announcements', data))
}

export function updateAnnouncement(id, data) {
  return unwrap(request.put(`/api/v1/admin/announcements/${id}`, data))
}

export function deleteAnnouncement(id) {
  return unwrap(request.delete(`/api/v1/admin/announcements/${id}`))
}

// ---------- 预约规则配置 ----------
export function updateConfig(data) {
  return unwrap(request.put('/api/v1/admin/config', data))
}
