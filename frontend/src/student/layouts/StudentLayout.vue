<script setup>
import Sidebar from './Sidebar.vue'
</script>

<template>
  <div class="student-layout">
    <Sidebar />
    <main class="main-content">
      <router-view />
    </main>
  </div>
</template>

<style scoped>
.student-layout {
  display: flex;
  min-height: 100vh;
  background: var(--bg-page);
}

.main-content {
  flex: 1;
  margin-left: var(--sidebar-collapsed);
  transition: margin-left var(--transition-normal);
  min-width: 0;
}
</style>
