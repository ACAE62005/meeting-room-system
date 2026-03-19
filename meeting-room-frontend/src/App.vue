<template>
  <div class="app-root">
    <div class="bg-orb orb-a" />
    <div class="bg-orb orb-b" />
    <router-view />
  </div>
</template>

<style>
.app-root {
  position: relative;
  min-height: 100vh;
  overflow-x: hidden;
}

.bg-orb {
  position: fixed;
  z-index: -1;
  width: 360px;
  height: 360px;
  border-radius: 999px;
  filter: blur(28px);
  opacity: 0.4;
  pointer-events: none;
}

.orb-a {
  top: -120px;
  left: -120px;
  background: radial-gradient(circle at 30% 30%, #8bd8ff, #3c8ef0);
}

.orb-b {
  right: -140px;
  bottom: -120px;
  background: radial-gradient(circle at 30% 30%, #ffd8a8, #ff9a62);
}
</style>
