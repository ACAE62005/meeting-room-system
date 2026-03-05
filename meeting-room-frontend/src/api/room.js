import http from './http'

export function getRoomList(params) {
  return http.get('/api/rooms', { params })
}

export function getRoomDetail(id) {
  return http.get(`/api/rooms/${id}`)
}

export function getTimeSlots(roomId, params) {
  return http.get(`/api/timeslots/${roomId}`, { params })
}
