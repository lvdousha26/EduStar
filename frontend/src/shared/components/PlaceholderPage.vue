<script setup>
defineProps({
  title: { type: String, required: true },
})
</script>

<template>
  <div class="page-container">
    <div class="glass-card" style="padding: 24px;">
      <h2>{{ title }}</h2>
      <p style="color: var(--color-text-secondary); margin-top: 12px;">功能开发中...</p>
    </div>
  </div>
</template>
