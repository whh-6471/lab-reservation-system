import request from '@/utils/request'

function unwrap(promise) {
  return promise.then((response) => response?.data)
}

// ---------- 设备台账 ----------
export function fetchEquipments(params) {
  return unwrap(request.get('/api/v1/equipments', { params }))
}

export function fetchEquipmentCategories() {
  return unwrap(request.get('/api/v1/equipments/categories'))
}

export function createEquipment(data) {
  return unwrap(request.post('/api/v1/admin/equipments', data))
}

export function updateEquipment(id, data) {
  return unwrap(request.put(`/api/v1/admin/equipments/${id}`, data))
}

export function deleteEquipment(id) {
  return unwrap(request.delete(`/api/v1/admin/equipments/${id}`))
}

export function changeEquipmentStatus(id, status) {
  return unwrap(request.patch(`/api/v1/admin/equipments/${id}/status`, { status }))
}

// ---------- 教室 ----------
export function fetchClassrooms(params) {
  return unwrap(request.get('/api/v1/classrooms', { params }))
}

export function fetchClassroomFilters() {
  return unwrap(request.get('/api/v1/classrooms/filters'))
}

export function createClassroom(data) {
  return unwrap(request.post('/api/v1/admin/classrooms', data))
}

export function updateClassroom(id, data) {
  return unwrap(request.put(`/api/v1/admin/classrooms/${id}`, data))
}

export function deleteClassroom(id) {
  return unwrap(request.delete(`/api/v1/admin/classrooms/${id}`))
}

export function changeClassroomStatus(id, status) {
  return unwrap(request.patch(`/api/v1/admin/classrooms/${id}/status`, { status }))
}
