import http from './http'

export function getAdminRoomPage(params) {
  return http.get('/api/admin/rooms', { params })
}

export function createAdminRoom(data) {
  return http.post('/api/admin/rooms', data)
}

export function updateAdminRoom(id, data) {
  return http.put(`/api/admin/rooms/${id}`, data)
}

export function deleteAdminRoom(id) {
  return http.delete(`/api/admin/rooms/${id}`)
}

export function getAdminEquipmentPage(params) {
  return http.get('/api/admin/equipments', { params })
}

export function createAdminEquipment(data) {
  return http.post('/api/admin/equipments', data)
}

export function updateAdminEquipment(id, data) {
  return http.put(`/api/admin/equipments/${id}`, data)
}

export function deleteAdminEquipment(id) {
  return http.delete(`/api/admin/equipments/${id}`)
}

export function getAdminReservationPage(params) {
  return http.get('/api/admin/reservations', { params })
}

export function createAdminReservation(data) {
  return http.post('/api/admin/reservations', data)
}

export function updateAdminReservation(id, data) {
  return http.put(`/api/admin/reservations/${id}`, data)
}

export function deleteAdminReservation(id) {
  return http.delete(`/api/admin/reservations/${id}`)
}

export function getAdminUserPage(params) {
  return http.get('/api/admin/users', { params })
}

export function createAdminUser(data) {
  return http.post('/api/admin/users', data)
}

export function updateAdminUser(id, data) {
  return http.put(`/api/admin/users/${id}`, data)
}

export function deleteAdminUser(id) {
  return http.delete(`/api/admin/users/${id}`)
}
