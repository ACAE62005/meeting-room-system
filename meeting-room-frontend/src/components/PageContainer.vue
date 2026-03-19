<template>
  <el-container class="page-layout" direction="vertical">
    <slot name="header" />
    <el-main class="page-main">
      <div class="page-content">
        <slot />
      </div>
    </el-main>
  </el-container>
</template>

<style scoped>
.page-layout {
  min-height: 100vh;
}

.page-main {
  width: 100%;
  padding: 24px;
}

.page-content {
  width: min(1180px, 100%);
  margin: 0 auto;
}

@media (max-width: 768px) {
  .page-main {
    padding: 14px;
  }
}
</style>
