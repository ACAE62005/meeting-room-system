<template>
  <page-container>
    <template #header>
      <app-header />
    </template>

    <el-card shadow="never" class="dashboard-card">
      <el-container class="admin-layout">
        <el-aside width="220px" class="admin-aside">
          <div class="menu-title">Admin Dashboard</div>
          <el-menu :default-active="activeMenu" router>
            <el-menu-item index="/admin/rooms">Room Management</el-menu-item>
            <el-menu-item index="/admin/equipments">Equipment Management</el-menu-item>
            <el-menu-item index="/admin/reservations">Reservation Management</el-menu-item>
            <el-menu-item index="/admin/users">User Management</el-menu-item>
          </el-menu>
        </el-aside>

        <el-main class="admin-main">
          <router-view />
        </el-main>
      </el-container>
    </el-card>
  </page-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import AppHeader from '../components/AppHeader.vue'
import PageContainer from '../components/PageContainer.vue'

const route = useRoute()

const activeMenu = computed(() => {
  if (route.path.startsWith('/admin/equipments')) {
    return '/admin/equipments'
  }
  if (route.path.startsWith('/admin/reservations')) {
    return '/admin/reservations'
  }
  if (route.path.startsWith('/admin/users')) {
    return '/admin/users'
  }
  return '/admin/rooms'
})
</script>

<style scoped>
.dashboard-card {
  padding: 0;
}

.admin-layout {
  min-height: 640px;
}

.admin-aside {
  border-right: 1px solid #ebeef5;
  background: #f8fafc;
}

.menu-title {
  padding: 20px 20px 12px;
  font-weight: 600;
  color: #1f2937;
}

.admin-main {
  padding: 20px;
}
</style>
