import { createRouter, createWebHistory } from 'vue-router'
import Home from '../views/Home.vue'
import MeetingRoomList from '../views/MeetingRoomList.vue'
import MeetingRoomDetail from '../views/MeetingRoomDetail.vue'
import ReservationPage from '../views/ReservationPage.vue'
import AdminDashboard from '../views/AdminDashboard.vue'

const routes = [
  { path: '/', name: 'Home', component: Home },
  { path: '/rooms', name: 'MeetingRoomList', component: MeetingRoomList },
  { path: '/rooms/:id', name: 'MeetingRoomDetail', component: MeetingRoomDetail, props: true },
  { path: '/reservation', name: 'ReservationPage', component: ReservationPage },
  { path: '/admin', name: 'AdminDashboard', component: AdminDashboard }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

export default router
