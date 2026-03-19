<template>
  <page-container>
    <template #header>
      <app-header />
    </template>

    <section class="hero-card">
      <div class="hero-content">
        <p class="hero-kicker">Meeting Room Scheduling Platform</p>
        <h1 class="hero-title">基于 SpringBoot 的会议室智能排期推荐系统</h1>
        <p class="hero-desc">
          系统提供会议室查询、时段查看、智能推荐与在线预约功能，
          支持根据参会人数、预约时间和设备需求生成推荐结果。
        </p>
        <el-space wrap>
          <el-button type="primary" size="large" @click="goRooms">进入智能推荐</el-button>
          <el-button size="large" @click="goReservation">进入预约中心</el-button>
        </el-space>
      </div>
    </section>

    <el-row :gutter="16" class="feature-row">
      <el-col :xs="24" :sm="12" :md="8">
        <el-card class="feature-card" shadow="never">
          <h3>会议室检索</h3>
          <p>支持按容量快速筛选会议室，便于完成基础查询与详情浏览。</p>
          <el-button link type="primary" @click="goRooms">前往列表</el-button>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="8">
        <el-card class="feature-card" shadow="never">
          <h3>智能推荐</h3>
          <p>采用容量、时间、设备三项评分策略，返回推荐结果并解释推荐原因。</p>
          <el-button link type="primary" @click="goRooms">体验推荐</el-button>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="24" :md="8">
        <el-card class="feature-card" shadow="never">
          <h3>在线预约</h3>
          <p>用户可以根据推荐结果直接跳转预约页面，完成时段选择与预约提交。</p>
          <el-button link type="primary" @click="goReservation">去预约</el-button>
        </el-card>
      </el-col>
    </el-row>
  </page-container>
</template>

<script setup>
import { useRouter } from 'vue-router'
import AppHeader from '../components/AppHeader.vue'
import PageContainer from '../components/PageContainer.vue'

const router = useRouter()

const goRooms = () => router.push('/rooms')
const goReservation = () => router.push('/reservation')
</script>

<style scoped>
.hero-card {
  position: relative;
  margin-bottom: 16px;
  padding: 40px 36px;
  border-radius: 20px;
  border: 1px solid rgba(48, 116, 187, 0.2);
  background:
    linear-gradient(120deg, rgba(44, 120, 196, 0.9), rgba(78, 178, 202, 0.85)),
    radial-gradient(circle at 80% 20%, rgba(255, 255, 255, 0.2), transparent 35%);
  box-shadow: 0 12px 34px rgba(31, 91, 153, 0.24);
  overflow: hidden;
}

.hero-content {
  max-width: 760px;
  color: #f6fbff;
}

.hero-kicker {
  margin: 0 0 8px;
  font-size: 13px;
  letter-spacing: 1.4px;
  text-transform: uppercase;
  color: rgba(255, 255, 255, 0.85);
}

.hero-title {
  margin: 0;
  font-size: 34px;
  line-height: 1.2;
}

.hero-desc {
  margin: 14px 0 24px;
  font-size: 15px;
  line-height: 1.7;
  color: rgba(255, 255, 255, 0.9);
}

.feature-row {
  margin-top: 4px;
}

.feature-card {
  height: 100%;
}

.feature-card h3 {
  margin: 0 0 8px;
  font-size: 18px;
}

.feature-card p {
  min-height: 52px;
  margin: 0 0 8px;
  color: #64788f;
  line-height: 1.6;
}

@media (max-width: 768px) {
  .hero-card {
    padding: 26px 18px;
  }

  .hero-title {
    font-size: 26px;
  }
}
</style>
