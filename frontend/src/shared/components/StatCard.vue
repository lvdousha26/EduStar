<script setup>
defineProps({
  icon: { type: Object, required: true },
  label: { type: String, required: true },
  value: { type: [String, Number], required: true },
  unit: { type: String, default: '' },
  color: { type: String, default: 'var(--color-primary)' },
})
</script>

<template>
  <div class="glass-card stat-card">
    <div class="stat-icon" :style="{ backgroundColor: color }">
      <el-icon :size="22"><component :is="icon" /></el-icon>
    </div>
    <div class="stat-body">
      <span class="stat-label">{{ label }}</span>
      <span class="stat-value">{{ value }}<small v-if="unit">{{ unit }}</small></span>
    </div>
  </div>
</template>

<style scoped>
.stat-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px 20px;
  flex: 1;
  min-width: 160px;
}

.stat-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--color-primary);
  color: #fff;
  flex-shrink: 0;
}

.stat-body {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.stat-label {
  font-size: 13px;
  color: var(--color-text-secondary);
}

.stat-value {
  font-size: 22px;
  font-weight: 700;
  color: var(--color-text-primary);
  letter-spacing: -0.5px;
}

.stat-value small {
  font-size: 13px;
  font-weight: 400;
  color: var(--color-text-secondary);
  margin-left: 2px;
}
</style>
