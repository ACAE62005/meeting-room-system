<template>
  <el-header class="app-header">
    <div class="header-inner">
      <div class="brand" @click="goHome">
        <span class="brand-badge">MR</span>
        <span class="brand-text">会议室智能排期推荐系统</span>
      </div>

      <div class="header-right">
        <el-menu class="nav-menu" mode="horizontal" :default-active="activePath" router :ellipsis="false">
          <el-menu-item index="/">首页</el-menu-item>
          <el-menu-item index="/rooms">会议室列表</el-menu-item>
          <el-menu-item index="/reservation">预约</el-menu-item>
          <el-menu-item v-if="appStore.isAdmin" index="/admin">管理后台</el-menu-item>
        </el-menu>

        <div class="user-panel">
          <template v-if="appStore.user">
            <span class="user-name">{{ appStore.user.username }}</span>
            <el-button text @click="handleLogout">退出登录</el-button>
          </template>
          <template v-else>
            <el-button type="primary" plain @click="goLogin">登录</el-button>
          </template>
        </div>
      </div>
    </div>
  </el-header>
</template>

<script setup>
import { computed } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import { useAppStore } from '../store'

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()

const activePath = computed(() => {
  if (route.path.startsWith('/rooms')) return '/rooms'
  if (route.path.startsWith('/reservation')) return '/reservation'
  if (route.path.startsWith('/admin')) return '/admin'
  return '/'
})

const goHome = () => {
  router.push('/')
}

const goLogin = () => {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

const handleLogout = () => {
  appStore.logout()
  ElMessage.success('已退出登录')
  if (route.path.startsWith('/reservation') || route.path.startsWith('/admin')) {
    router.push('/')
  }
}
</script>

<style scoped>
.app-header {
  position: sticky;
  top: 0;
  z-index: 12;
  width: 100%;
  height: auto;
  padding: 10px 20px;
  background: rgba(246, 251, 255, 0.85);
  border-bottom: 1px solid rgba(58, 104, 158, 0.14);
  backdrop-filter: blur(10px);
}

.header-inner {
  width: min(1180px, 100%);
  margin: 0 auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
}

.brand-badge {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 13px;
  font-weight: 700;
  background: linear-gradient(135deg, #2f7ed8, #43a2df);
}

.brand-text {
  font-size: 16px;
  font-weight: 700;
  color: #253247;
}

.nav-menu {
  border-bottom: none;
  background: transparent;
}

.nav-menu :deep(.el-menu) {
  border-bottom: none;
  background: transparent;
}

.nav-menu :deep(.el-menu-item) {
  height: 42px;
  border-radius: 10px;
}

.nav-menu :deep(.el-menu-item.is-active) {
  background: rgba(47, 126, 216, 0.12);
}

.user-panel {
  display: flex;
  align-items: center;
  gap: 10px;
  white-space: nowrap;
}

.user-name {
  color: #314760;
  font-size: 14px;
  font-weight: 600;
}

@media (max-width: 768px) {
  .app-header {
    padding: 8px 10px;
  }

  .header-inner {
    align-items: flex-start;
    flex-direction: column;
    gap: 8px;
  }

  .header-right {
    width: 100%;
    align-items: flex-start;
    flex-direction: column;
  }

  .brand-text {
    font-size: 14px;
  }
}
</style>
