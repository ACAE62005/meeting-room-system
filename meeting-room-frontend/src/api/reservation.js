import http from './http'

export function createReservation(data) {
  return http.post('/api/reservations', data)
}

export function cancelReservation(id) {
  return http.delete(`/api/reservations/${id}`)
}
