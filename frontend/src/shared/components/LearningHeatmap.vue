<script setup>
import { computed } from 'vue'
import { CalendarHeatmap } from 'vue3-calendar-heatmap'
import 'vue3-calendar-heatmap/dist/style.css'

const props = defineProps({
  values: {
    type: Array,
    default: () => [],
  },
  title: {
    type: String,
    default: '',
  },
})

const endDate = computed(() => {
  if (props.values.length === 0) return ''
  return props.values[props.values.length - 1].date
})

const rangeColor = ['#ebedf0', '#9be9a8', '#40c463', '#30a14e', '#216e39']
const locale = {
  months: ['1月','2月','3月','4月','5月','6月','7月','8月','9月','10月','11月','12月'],
  days: ['日','一','二','三','四','五','六'],
  on: '',
  less: '少',
  more: '多',
}
</script>

<template>
  <div class="glass-card heatmap-card">
    <h3 v-if="title" class="card-title">{{ title }}</h3>
    <CalendarHeatmap
      v-if="values.length > 0"
      :values="values"
      :end-date="endDate"
      :max="4"
      :range-color="rangeColor"
      :locale="locale"
    />
    <p v-else class="empty-hint">暂无学习记录</p>
  </div>
</template>

<style scoped>
.heatmap-card {
  padding: 20px 24px;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0 0 16px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.empty-hint {
  text-align: center;
  color: var(--color-text-secondary);
  font-size: 14px;
  padding: 32px 0;
  margin: 0;
}
</style>
