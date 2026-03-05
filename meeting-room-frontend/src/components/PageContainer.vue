<template>
  <el-container class="page-layout">
    <slot name="header" />
    <el-main class="page-main">
      <slot />
    </el-main>
  </el-container>
</template>

<style scoped>
.page-layout {
  min-height: 100vh;
}

.page-main {
  max-width: 1100px;
  margin: 0 auto;
  width: 100%;
  padding: 24px;
}
</style>
