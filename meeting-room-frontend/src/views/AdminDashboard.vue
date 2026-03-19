<template>
  <page-container>
    <template #header>
      <app-header />
    </template>

    <section class="admin-intro">
      <h2 class="section-heading">管理后台</h2>
      <p class="section-subheading">统一维护会议室、设备、预约和用户数据。</p>
    </section>

    <el-card shadow="never" class="dashboard-card">
      <el-container class="admin-layout">
        <el-aside width="220px" class="admin-aside">
          <div class="menu-title">管理后台</div>
          <el-menu :default-active="activeMenu" router>
            <el-menu-item index="/admin/rooms">会议室管理</el-menu-item>
            <el-menu-item index="/admin/equipments">设备管理</el-menu-item>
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
  return '/admin/rooms'
})
</script>

<style scoped>
.dashboard-card {
  padding: 0;
}

.admin-intro {
  margin-bottom: 14px;
  padding: 18px 20px;
  border-radius: 16px;
  border: 1px solid rgba(37, 93, 147, 0.15);
  background: rgba(255, 255, 255, 0.72);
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
