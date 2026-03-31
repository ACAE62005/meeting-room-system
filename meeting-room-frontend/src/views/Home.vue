<template>
  <page-container>
    <template #header>
      <app-header />
    </template>

    <section class="page-hero home-hero">
      <div class="hero-eyebrow">Meeting Intelligence</div>
      <h1 class="section-heading hero-title">更快找到合适的会议室，更少做重复选择</h1>
      <p class="section-subheading hero-desc">
        系统根据参会人数、预约时间和设备需求给出推荐结果，并支持直接跳转预约。
        整体流程只保留检索、判断、预约三件事。
      </p>

      <div class="hero-actions">
        <el-button type="primary" size="large" @click="goRooms">开始推荐</el-button>
        <el-button size="large" @click="goReservation">进入预约中心</el-button>
      </div>
    </section>

    <section class="feature-grid">
      <el-card v-for="feature in features" :key="feature.title" shadow="never" class="feature-card">
        <div class="feature-no">{{ feature.no }}</div>
        <h2>{{ feature.title }}</h2>
        <p>{{ feature.desc }}</p>
        <el-button type="primary" plain @click="go(feature.path)">{{ feature.action }}</el-button>
      </el-card>
    </section>
  </page-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import AppHeader from '../components/AppHeader.vue'
import PageContainer from '../components/PageContainer.vue'
import { useAppStore } from '../store'

const router = useRouter()
const appStore = useAppStore()

const features = computed(() => {
  const items = [
    {
      no: '01',
      title: '智能推荐',
      desc: '按容量、时间和设备匹配会议室，减少人工筛选。',
      action: '去推荐',
      path: '/rooms'
    },
    {
      no: '02',
      title: '在线预约',
      desc: '从推荐结果直接带入房间和时段，缩短预约路径。',
      action: '去预约',
      path: '/reservation'
    }
  ]

  if (appStore.isAdmin) {
    items.push({
      no: '03',
      title: '后台管理',
      desc: '管理员维护会议室和设备信息，保证前台数据可用。',
      action: '查看后台',
      path: '/admin'
    })
  } else if (appStore.user) {
    items.push({
      no: '03',
      title: '我的预约',
      desc: '查看个人预约记录、取消预约，并继续处理后续安排。',
      action: '查看记录',
      path: '/my-reservations'
    })
  } else {
    items.push({
      no: '03',
      title: '账号登录',
      desc: '登录后可提交预约、查看记录，并按角色进入对应功能区。',
      action: '去登录',
      path: '/login'
    })
  }

  return items
})

const go = (path) => router.push(path)
const goRooms = () => router.push('/rooms')
const goReservation = () => router.push('/reservation')
</script>

<style scoped>
.home-hero {
  text-align: left;
}

.hero-title {
  max-width: 760px;
}

.hero-desc {
  margin-top: 18px;
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 26px;
}

.feature-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.feature-card {
  height: 100%;
}

.feature-no {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  margin-bottom: 16px;
  border-radius: 14px;
  background: rgba(31, 111, 209, 0.1);
  color: var(--primary);
  font-weight: 800;
}

.feature-card h2 {
  margin: 0 0 10px;
  font-size: 1.18rem;
}

.feature-card p {
  margin: 0 0 18px;
  color: var(--text-sub);
  line-height: 1.8;
}

@media (max-width: 900px) {
  .feature-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .hero-actions {
    flex-direction: column;
  }
}
</style>
