import http from './http'

export function createReservation(data) {
  return http.post('/api/reservations', data)
}

export function getMyReservations() {
  return http.get('/api/reservations/mine')
}

export function cancelReservation(id) {
  return http.delete(`/api/reservations/${id}`)
}

export function deleteReservationRecord(id) {
  return http.delete(`/api/reservations/${id}/record`)
}
