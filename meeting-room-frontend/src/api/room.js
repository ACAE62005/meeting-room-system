import http from './http'

export function getRoomList(params) {
  return http.get('/api/rooms', { params })
}

export function getRecommendedRooms(data) {
  return http.post('/api/rooms/recommend', data)
}

export function getRoomDetail(id) {
  return http.get(`/api/rooms/${id}`)
}

export function getTimeSlots(roomId, params) {
  return http.get(`/api/timeslots/${roomId}`, { params })
}
