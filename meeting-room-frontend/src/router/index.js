import { createRouter, createWebHashHistory } from 'vue-router'
import Home from '../views/Home.vue'
import LoginPage from '../views/LoginPage.vue'
import MeetingRoomList from '../views/MeetingRoomList.vue'
import MeetingRoomDetail from '../views/MeetingRoomDetail.vue'
import ReservationPage from '../views/ReservationPage.vue'
import MyReservationsPage from '../views/MyReservationsPage.vue'
import AdminDashboard from '../views/AdminDashboard.vue'
import RoomManagement from '../views/RoomManagement.vue'
import EquipmentManagement from '../views/EquipmentManagement.vue'
import { useAppStore } from '../store'

const routes = [
  { path: '/', name: 'Home', component: Home },
  { path: '/login', name: 'LoginPage', component: LoginPage },
  { path: '/rooms', name: 'MeetingRoomList', component: MeetingRoomList },
  { path: '/rooms/:id', name: 'MeetingRoomDetail', component: MeetingRoomDetail, props: true },
  { path: '/reservation', name: 'ReservationPage', component: ReservationPage, meta: { requiresAuth: true } },
  { path: '/my-reservations', name: 'MyReservationsPage', component: MyReservationsPage, meta: { requiresAuth: true } },
  {
    path: '/admin',
    component: AdminDashboard,
    meta: { requiresAuth: true, requiresAdmin: true },
    children: [
      { path: '', redirect: '/admin/rooms' },
      { path: 'rooms', name: 'AdminRoomManagement', component: RoomManagement },
      { path: 'equipments', name: 'AdminEquipmentManagement', component: EquipmentManagement }
    ]
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach((to) => {
  const appStore = useAppStore()
  const hasToken = !!(appStore.token || localStorage.getItem('token'))
  const user = appStore.user || (() => {
    const userRaw = localStorage.getItem('user')
    return userRaw ? JSON.parse(userRaw) : null
  })()

  if (to.meta.requiresAuth && !hasToken) {
    return {
      path: '/login',
      query: { redirect: to.fullPath }
    }
  }

  if (to.path === '/login' && hasToken) {
    return '/'
  }

  if (to.meta.requiresAdmin && user?.role !== 'ADMIN') {
    return '/'
  }

  return true
})

export default router
