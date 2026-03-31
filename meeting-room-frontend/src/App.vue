<template>
  <div class="app-root">
    <div class="bg-grid" />
    <div class="bg-orb orb-a" />
    <div class="bg-orb orb-b" />
    <div class="bg-orb orb-c" />
    <router-view />
  </div>
</template>

<style>
.app-root {
  position: relative;
  min-height: 100vh;
  overflow-x: clip;
}

.bg-grid,
.bg-orb {
  position: fixed;
  inset: 0;
  z-index: -1;
  pointer-events: none;
}

.bg-grid {
  opacity: 0.46;
  background-image:
    linear-gradient(rgba(33, 91, 152, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(33, 91, 152, 0.045) 1px, transparent 1px);
  background-size: 40px 40px;
  mask-image: linear-gradient(180deg, rgba(0, 0, 0, 0.66), transparent 88%);
}

.bg-orb {
  border-radius: 999px;
  filter: blur(48px);
}

.orb-a {
  top: -180px;
  left: -140px;
  width: 420px;
  height: 420px;
  background: radial-gradient(circle at 30% 30%, rgba(123, 198, 255, 0.84), rgba(72, 137, 225, 0.24) 64%, transparent 76%);
}

.orb-b {
  right: -180px;
  top: 12%;
  width: 420px;
  height: 420px;
  background: radial-gradient(circle at 30% 30%, rgba(255, 192, 148, 0.72), rgba(255, 137, 86, 0.18) 62%, transparent 76%);
}

.orb-c {
  right: 22%;
  bottom: -220px;
  width: 520px;
  height: 520px;
  background: radial-gradient(circle at 50% 50%, rgba(51, 127, 214, 0.18), transparent 72%);
}
</style>
