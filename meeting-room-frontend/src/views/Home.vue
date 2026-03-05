<template>
  <page-container>
    <template #header>
      <app-header />
    </template>

    <el-card>
      <h2>会议室智能调度推荐系统</h2>
      <p>欢迎使用系统，请从顶部导航进入功能页面。</p>
      <el-space>
        <el-button type="primary" @click="$router.push('/rooms')">查看会议室</el-button>
        <el-button @click="$router.push('/reservation')">去预约</el-button>
      </el-space>
    </el-card>
  </page-container>
</template>

<script setup>
import AppHeader from '../components/AppHeader.vue'
import PageContainer from '../components/PageContainer.vue'
</script>
