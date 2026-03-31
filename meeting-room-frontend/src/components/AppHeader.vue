<template>
  <header class="app-header">
    <div class="header-inner glass-surface">
      <div class="brand" @click="goHome">
        <div class="brand-badge">MR</div>
        <div class="brand-copy">
          <div class="brand-title">会议室智能排期推荐系统</div>
        </div>
      </div>

      <nav class="nav-list" aria-label="主导航">
        <button
          v-for="item in navItems"
          :key="item.path"
          type="button"
          class="nav-pill"
          :class="{ 'is-active': activePath === item.path }"
          @click="go(item.path)"
        >
          {{ item.label }}
        </button>
      </nav>

      <div class="header-actions">
        <template v-if="appStore.user">
          <div class="user-panel">
            <span class="user-greeting">你好，{{ appStore.user.username }}</span>
            <el-button type="primary" plain @click="handleLogout">退出登录</el-button>
          </div>
        </template>
        <template v-else>
          <el-button type="primary" @click="goLogin">登录 / 注册</el-button>
        </template>
      </div>
    </div>
  </header>
</template>

<script setup>
import { computed } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import { useAppStore } from '../store'

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()

const navItems = computed(() => {
  const items = [
    { label: '首页', path: '/' },
    { label: '会议室', path: '/rooms' },
    { label: '预约中心', path: '/reservation' }
  ]

  if (appStore.user) {
    items.push({ label: '我的预约', path: '/my-reservations' })
  }

  if (appStore.isAdmin) {
    items.push({ label: '管理后台', path: '/admin' })
  }

  return items
})

const activePath = computed(() => {
  if (route.path.startsWith('/rooms')) return '/rooms'
  if (route.path.startsWith('/reservation')) return '/reservation'
  if (route.path.startsWith('/my-reservations')) return '/my-reservations'
  if (route.path.startsWith('/admin')) return '/admin'
  return '/'
})

const goHome = () => {
  router.push('/')
}

const go = (path) => {
  router.push(path)
}

const goLogin = () => {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

const handleLogout = () => {
  appStore.logout()
  ElMessage.success('已退出登录')
  if (
    route.path.startsWith('/reservation')
    || route.path.startsWith('/my-reservations')
    || route.path.startsWith('/admin')
  ) {
    router.push('/')
  }
}
</script>

<style scoped>
.app-header {
  position: sticky;
  top: 0;
  z-index: 20;
  padding: 14px var(--page-gutter) 0;
}

.header-inner {
  width: min(var(--container-width), 100%);
  margin: 0 auto;
  display: grid;
  grid-template-columns: auto 1fr auto;
  align-items: center;
  gap: 18px;
  padding: 16px 20px;
  border-radius: 24px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
  cursor: pointer;
}

.brand-badge {
  flex: 0 0 auto;
  width: 46px;
  height: 46px;
  border-radius: 16px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 0.94rem;
  font-weight: 800;
  letter-spacing: 0.08em;
  background:
    linear-gradient(140deg, #1f6fd1, #5eb9f6),
    linear-gradient(140deg, rgba(255, 255, 255, 0.24), transparent);
  box-shadow: 0 12px 28px rgba(31, 111, 209, 0.24);
}

.brand-copy {
  min-width: 0;
}

.brand-title {
  overflow: hidden;
  color: var(--text-main);
  font-size: 1rem;
  font-weight: 800;
  letter-spacing: -0.02em;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.nav-list {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  min-width: 0;
  overflow-x: auto;
  scrollbar-width: none;
}

.nav-list::-webkit-scrollbar {
  display: none;
}

.nav-pill {
  min-width: max-content;
  padding: 11px 16px;
  border: none;
  border-radius: 999px;
  background: transparent;
  color: var(--text-sub);
  font-size: 0.94rem;
  font-weight: 700;
  cursor: pointer;
  transition:
    transform 0.2s ease,
    background-color 0.2s ease,
    color 0.2s ease,
    box-shadow 0.2s ease;
}

.nav-pill:hover,
.nav-pill:focus-visible {
  color: var(--text-main);
  background: rgba(255, 255, 255, 0.72);
  box-shadow: inset 0 0 0 1px rgba(24, 76, 129, 0.08);
  outline: none;
}

.nav-pill.is-active {
  color: #fff;
  background: linear-gradient(135deg, var(--primary), #4f95ee);
  box-shadow: 0 12px 24px rgba(31, 111, 209, 0.2);
}

.header-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
}

.user-panel {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-greeting {
  color: var(--text-main);
  font-size: 0.92rem;
  font-weight: 700;
  white-space: nowrap;
}

@media (max-width: 1080px) {
  .header-inner {
    grid-template-columns: 1fr;
  }

  .nav-list {
    justify-content: flex-start;
  }

  .header-actions {
    justify-content: space-between;
    flex-wrap: wrap;
  }
}

@media (max-width: 768px) {
  .app-header {
    padding-top: 10px;
  }

  .header-inner {
    gap: 14px;
    padding: 14px 16px;
    border-radius: 20px;
  }

  .brand-title {
    font-size: 0.94rem;
  }

  .user-panel {
    width: 100%;
  }

  .user-panel {
    justify-content: space-between;
  }
}
</style>
