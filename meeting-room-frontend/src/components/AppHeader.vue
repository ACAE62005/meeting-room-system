<template>
  <el-header class="app-header">
    <el-menu mode="horizontal" :default-active="activePath" router>
      <el-menu-item index="/">首页</el-menu-item>
      <el-menu-item index="/rooms">会议室列表</el-menu-item>
      <el-menu-item index="/reservation">预约</el-menu-item>
      <el-menu-item index="/admin">管理后台</el-menu-item>
    </el-menu>
  </el-header>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const activePath = computed(() => route.path)
</script>

<style scoped>
.app-header {
  padding: 0;
  background: #fff;
  border-bottom: 1px solid #eee;
}
</style>
