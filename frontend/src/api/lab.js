import request from '@/utils/request'

function unwrap(promise) {
  return promise.then((response) => response?.data)
}

export function fetchLabs(params) {
  return unwrap(request.get('/api/v1/labs', { params }))
}

export function fetchLab(id) {
  return unwrap(request.get(`/api/v1/labs/${id}`))
}

export function fetchLabSchedule(id, date) {
  return unwrap(request.get(`/api/v1/labs/${id}/schedule`, { params: { date } }))
}

export function fetchLabEquipments(id) {
  return unwrap(request.get(`/api/v1/labs/${id}/equipments`))
}

export function createLab(data) {
  return unwrap(request.post('/api/v1/admin/labs', data))
}

export function updateLab(id, data) {
  return unwrap(request.put(`/api/v1/admin/labs/${id}`, data))
}

export function deleteLab(id) {
  return unwrap(request.delete(`/api/v1/admin/labs/${id}`))
}

export function uploadLabImage(file) {
  const formData = new FormData()
  formData.append('file', file)
  return unwrap(request.post('/api/v1/admin/uploads/lab-image', formData))
}
