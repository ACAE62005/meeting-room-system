<template>
  <page-container>
    <template #header>
      <app-header />
    </template>

    <el-row :gutter="16">
      <el-col :span="8">
        <el-card>
          <div>会议室总数</div>
          <h2>{{ stats.roomCount }}</h2>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card>
          <div>可用时段</div>
          <h2>{{ stats.freeSlotCount }}</h2>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card>
          <div>预约总数</div>
          <h2>{{ stats.reservationCount }}</h2>
        </el-card>
      </el-col>
    </el-row>
  </page-container>
</template>

<script setup>
import { reactive } from 'vue'
import AppHeader from '../components/AppHeader.vue'
import PageContainer from '../components/PageContainer.vue'

const stats = reactive({
  roomCount: 0,
  freeSlotCount: 0,
  reservationCount: 0
})
</script>
