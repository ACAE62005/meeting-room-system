<template>
  <page-container>
    <template #header>
      <app-header />
    </template>

    <section class="page-hero">
      <div class="toolbar-line toolbar-line--wrap">
        <div>
          <div class="hero-eyebrow">Admin Workspace</div>
          <h1 class="section-heading">管理后台</h1>
          <p class="section-subheading">
            统一维护会议室、设备与基础资源数据。后台界面聚焦于高频维护动作，让信息检索和编辑更直接。
          </p>
        </div>

        <div class="metric-grid hero-metrics">
          <article v-for="item in adminMetrics" :key="item.label" class="metric-card">
            <span class="metric-label">{{ item.label }}</span>
            <strong class="metric-value">{{ item.value }}</strong>
            <span class="metric-note">{{ item.note }}</span>
          </article>
        </div>
      </div>
    </section>

    <div class="admin-shell">
      <aside class="admin-side soft-panel">
        <div class="menu-head">
          <h2>后台导航</h2>
          <p>选择需要维护的资源模块。</p>
        </div>

        <button
          v-for="item in menuItems"
          :key="item.path"
          type="button"
          class="menu-item"
          :class="{ 'is-active': activeMenu === item.path }"
          @click="go(item.path)"
        >
          <div class="menu-item__title">{{ item.label }}</div>
          <div class="menu-item__desc">{{ item.desc }}</div>
        </button>
      </aside>

      <div class="admin-content">
        <router-view />
      </div>
    </div>
  </page-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppHeader from '../components/AppHeader.vue'
import PageContainer from '../components/PageContainer.vue'

const route = useRoute()
const router = useRouter()

const menuItems = [
  {
    label: '会议室管理',
    path: '/admin/rooms',
    desc: '维护会议室名称、容量、位置、状态与设备信息。'
  },
  {
    label: '设备管理',
    path: '/admin/equipments',
    desc: '维护会议室关联设备，保证推荐与预约数据准确。'
  }
]

const adminMetrics = [
  { label: '核心模块', value: '2', note: '覆盖会议室与设备两类核心资源。' },
  { label: '维护方式', value: 'CRUD', note: '支持新增、搜索、编辑和删除。' },
  { label: '视图目标', value: '清晰', note: '减少后台页面的信息噪音，提升运维效率。' }
]

const activeMenu = computed(() => {
  if (route.path.startsWith('/admin/equipments')) {
    return '/admin/equipments'
  }
  return '/admin/rooms'
})

const go = (path) => {
  router.push(path)
}
</script>

<style scoped>
.hero-metrics {
  width: min(520px, 100%);
}

.admin-shell {
  display: grid;
  grid-template-columns: 280px minmax(0, 1fr);
  gap: 18px;
  align-items: start;
}

.admin-side {
  position: sticky;
  top: 108px;
  padding: 18px;
  border-radius: 24px;
}

.menu-head h2 {
  margin: 0 0 8px;
  font-size: 1.15rem;
}

.menu-head p {
  margin: 0 0 18px;
  color: var(--text-sub);
  line-height: 1.75;
}

.menu-item {
  width: 100%;
  padding: 16px 18px;
  border: 1px solid rgba(24, 81, 137, 0.08);
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.68);
  text-align: left;
  cursor: pointer;
  transition:
    transform 0.2s ease,
    border-color 0.2s ease,
    box-shadow 0.2s ease;
}

.menu-item + .menu-item {
  margin-top: 12px;
}

.menu-item:hover {
  transform: translateY(-1px);
  border-color: rgba(31, 111, 209, 0.18);
}

.menu-item.is-active {
  border-color: rgba(31, 111, 209, 0.22);
  background: linear-gradient(135deg, rgba(31, 111, 209, 0.12), rgba(255, 132, 82, 0.1));
  box-shadow: 0 18px 36px rgba(18, 62, 110, 0.08);
}

.menu-item__title {
  margin-bottom: 6px;
  color: var(--text-main);
  font-size: 1rem;
  font-weight: 800;
}

.menu-item__desc {
  color: var(--text-sub);
  line-height: 1.7;
}

.admin-content {
  min-width: 0;
}

@media (max-width: 1024px) {
  .admin-shell {
    grid-template-columns: 1fr;
  }

  .admin-side {
    position: static;
  }
}
</style>
