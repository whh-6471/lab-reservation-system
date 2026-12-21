import request from '@/utils/request'

function unwrap(promise) {
  return promise.then((response) => response?.data)
}

export function fetchTeacherAudits(params) {
  return unwrap(request.get('/api/v1/teacher/audits', { params }))
}

export function auditReservation(id, data) {
  return unwrap(request.post(`/api/v1/teacher/audits/${id}`, data))
}

export function fetchTeacherReservations(params) {
  return unwrap(request.get('/api/v1/teacher/reservations', { params }))
}
