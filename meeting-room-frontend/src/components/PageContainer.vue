<template>
  <div class="page-layout">
    <slot name="header" />
    <main class="page-main">
      <div class="page-content">
        <slot />
      </div>
    </main>
  </div>
</template>

<style scoped>
.page-layout {
  min-height: 100vh;
}

.page-main {
  width: 100%;
  padding: 18px var(--page-gutter) 40px;
}

.page-content {
  width: min(var(--container-width), 100%);
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

@media (max-width: 768px) {
  .page-main {
    padding-top: 14px;
    padding-bottom: 28px;
  }

  .page-content {
    gap: 14px;
  }
}
</style>
