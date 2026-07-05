<script setup>
defineProps({
  id: { type: Number, default: null },
  title: { type: String, required: true },
  teacher: { type: String, required: true },
  rating: { type: Number, default: 4.5 },
  tags: { type: Array, default: () => [] },
  coverColor: { type: String, default: '#409eff' },
  compact: { type: Boolean, default: false },
})

const emit = defineEmits(['click'])
</script>

<template>
  <div :class="['glass-card course-card', { compact }]" @click="emit('click')">
    <div class="card-cover" :style="{ background: coverColor }">
      <el-icon :size="36" color="rgba(255,255,255,0.8)"><Reading /></el-icon>
    </div>
    <div class="card-info">
      <h4 class="card-title">{{ title }}</h4>
      <p class="card-teacher">{{ teacher }}</p>
      <div class="card-meta">
        <span class="card-rating">
          <el-icon :size="14"><StarFilled /></el-icon>
          {{ rating }}
        </span>
        <span class="card-tags">
          <span v-for="tag in tags.slice(0, 2)" :key="tag" class="tag">#{{ tag }}</span>
        </span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.course-card {
  padding: 0;
  overflow: hidden;
  cursor: pointer;
  min-width: 220px;
  flex-shrink: 0;
}

.course-card.compact {
  min-width: unset;
  flex: 1;
}

.card-cover {
  height: 120px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-card) var(--radius-card) 0 0;
}

.compact .card-cover {
  height: 100px;
}

.card-info {
  padding: 14px 16px;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin-bottom: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.card-teacher {
  font-size: 13px;
  color: var(--color-text-secondary);
  margin-bottom: 8px;
}

.card-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.card-rating {
  display: flex;
  align-items: center;
  gap: 3px;
  font-size: 13px;
  color: var(--color-warning);
  font-weight: 600;
}

.card-tags {
  display: flex;
  gap: 4px;
}

.tag {
  font-size: 11px;
  color: var(--color-primary);
  background: rgba(64, 158, 255, 0.08);
  padding: 1px 6px;
  border-radius: 4px;
}
</style>
