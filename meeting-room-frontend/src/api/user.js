import http from './http'

export function login(data) {
  return http.post('/api/user/login', data)
}

export function register(data) {
  return http.post('/api/user/register', data)
}
