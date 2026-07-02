<script setup>
import HomeBanner from '@/student/components/HomeBanner.vue'
</script>

<template>
  <div class="page-container">
    <!-- 区块1: Banner轮播 -->
    <HomeBanner />

    <!-- 区块2: 统计卡片 -->
    <div class="stats-row" style="display: flex; gap: 16px; margin-bottom: 24px;">
      <div v-for="i in 5" :key="i" class="glass-card stat-card" style="flex: 1; height: 100px;">
        <div style="display: flex; align-items: center; justify-content: center; height: 100%; color: var(--color-text-secondary);">
          统计卡片 {{ i }}
        </div>
      </div>
    </div>

    <!-- 区块3-10: 后续内容占位 -->
    <div v-for="block in ['为你推荐', '热门分类', '学习趋势', '待闯关提醒', '热力图预览', '最新公告', '页脚']" :key="block" class="glass-card" style="height: 200px; margin-bottom: 24px;">
      <div style="display: flex; align-items: center; justify-content: center; height: 100%; color: var(--color-text-secondary);">
        {{ block }}（待实现）
      </div>
    </div>
  </div>
</template>

<style scoped>
.stat-card:hover {
  transform: translateY(-4px);
}
</style>
