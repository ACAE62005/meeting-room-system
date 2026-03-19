import { defineStore } from 'pinia'

export const useAppStore = defineStore('app', {
  state: () => ({
    user: null,
    token: ''
  }),
  getters: {
    isAdmin: (state) => state.user?.role === 'ADMIN'
  },
  actions: {
    initializeFromStorage() {
      const token = localStorage.getItem('token') || ''
      const userRaw = localStorage.getItem('user')
      this.token = token
      this.user = userRaw ? JSON.parse(userRaw) : null
    },
    setUser(user) {
      this.user = user
      if (user) {
        localStorage.setItem('user', JSON.stringify(user))
      } else {
        localStorage.removeItem('user')
      }
    },
    setToken(token) {
      this.token = token
      if (token) {
        localStorage.setItem('token', token)
      } else {
        localStorage.removeItem('token')
      }
    },
    logout() {
      this.user = null
      this.token = ''
      localStorage.removeItem('token')
      localStorage.removeItem('user')
    }
  }
})
