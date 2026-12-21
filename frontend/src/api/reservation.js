import request from '@/utils/request'

function unwrap(promise) {
  return promise.then((response) => response?.data)
}

export function fetchReservationOptions() {
  return unwrap(request.get('/api/v1/reservations/options'))
}

export function createReservation(data) {
  return unwrap(request.post('/api/v1/reservations', data))
}

export function fetchMyReservations(params) {
  return unwrap(request.get('/api/v1/reservations/my', { params }))
}

export function fetchReservationDetail(id) {
  return unwrap(request.get(`/api/v1/reservations/${id}`))
}

export function fetchReservationAudits(id) {
  return unwrap(request.get(`/api/v1/reservations/${id}/audits`))
}

export function cancelReservation(id, reason) {
  return unwrap(request.post(`/api/v1/reservations/${id}/cancel`, { reason }))
}

export function fetchAnnouncements(params) {
  return unwrap(request.get('/api/v1/announcements', { params }))
}

export function fetchLatestAnnouncements() {
  return unwrap(request.get('/api/v1/announcements/latest'))
}

export function fetchConfig() {
  return unwrap(request.get('/api/v1/config'))
}
