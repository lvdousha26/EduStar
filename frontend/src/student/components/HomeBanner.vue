<script setup>
import { ref, onMounted, onUnmounted, watch, computed } from 'vue'
import { ArrowRight, ArrowLeft } from '@element-plus/icons-vue'
import request from '@/shared/utils/request'

const banners = ref([])
const currentIndex = ref(0)
const direction = ref(1) // 1=右滑, -1=左滑
const isTransitioning = ref(false)
const showArrows = ref(false)

let timer = null
const INTERVAL = 5000

const visibleBanners = computed(() => {
  if (banners.value.length === 0) return []
  // 在首尾各克隆一张实现无缝循环
  const list = banners.value
  if (list.length === 1) return list
  return [list[list.length - 1], ...list, list[0]]
})

const realIndex = computed(() => {
  if (banners.value.length <= 1) return 0
  if (currentIndex.value === 0) return banners.value.length - 1
  if (currentIndex.value === visibleBanners.value.length - 1) return 0
  return currentIndex.value - 1
})

const trackStyle = computed(() => {
  const offset = -currentIndex.value * 100
  return {
    transform: `translateX(${offset}%)`,
    transition: isTransitioning.value ? 'transform 0.8s cubic-bezier(0.4, 0, 0.2, 1)' : 'none',
  }
})

const bannerStyle = (banner) => {
  if (banner.imageUrl) {
    return { backgroundImage: `url(${banner.imageUrl})`, backgroundSize: 'cover', backgroundPosition: 'center' }
  }
  if (banner.bgColor) {
    return { background: banner.bgColor }
  }
  return { background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)' }
}

function startTimer() {
  stopTimer()
  timer = setInterval(() => next(), INTERVAL)
}

function stopTimer() {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
}

function next() {
  if (banners.value.length <= 1 || isTransitioning.value) return
  direction.value = 1
  isTransitioning.value = true
  currentIndex.value++
}

function prev() {
  if (banners.value.length <= 1 || isTransitioning.value) return
  direction.value = -1
  isTransitioning.value = true
  currentIndex.value--
}

function goTo(index) {
  if (banners.value.length <= 1 || isTransitioning.value) return
  direction.value = index > realIndex.value ? 1 : -1
  isTransitioning.value = true
  currentIndex.value = index + 1 // +1 因为 visibleBanners 首部有克隆
}

function handleTransitionEnd(event) {
  if (event.target !== event.currentTarget || event.propertyName !== 'transform') return
  isTransitioning.value = false
  // 到达克隆体时无缝跳回真实位置
  if (currentIndex.value === 0) {
    currentIndex.value = banners.value.length
  } else if (currentIndex.value === visibleBanners.value.length - 1) {
    currentIndex.value = 1
  }
}

function handleBannerClick(banner) {
  if (banner.buttonLink) {
    window.location.href = banner.buttonLink
  }
}

onMounted(async () => {
  try {
    const res = await request.get('/banners/active')
    banners.value = res.data || []
    if (banners.value.length > 1) {
      currentIndex.value = 1 // 从第一个真实 banner 开始
      startTimer()
    }
  } catch {
    // 无 banner 时保持空状态
  }
})

onUnmounted(() => {
  stopTimer()
})
</script>

<template>
  <div
    v-if="banners.length > 0"
    class="home-banner"
    @mouseenter="showArrows = true; stopTimer()"
    @mouseleave="showArrows = false; startTimer()"
  >
    <div class="banner-track" :style="trackStyle" @transitionend="handleTransitionEnd">
      <div
        v-for="(b, i) in visibleBanners"
        :key="i"
        class="banner-slide"
        :style="bannerStyle(b)"
        @click="handleBannerClick(b)"
      >
        <div class="banner-overlay">
          <div class="banner-content">
            <div class="banner-text">
              <h1 class="banner-title">{{ b.title }}</h1>
              <p v-if="b.subtitle" class="banner-subtitle">{{ b.subtitle }}</p>
              <button v-if="b.buttonText" class="banner-cta" @click.stop="handleBannerClick(b)">
                {{ b.buttonText }}
                <el-icon class="cta-arrow"><ArrowRight /></el-icon>
              </button>
            </div>
            <div v-if="b.imageUrl" class="banner-image">
              <img :src="b.imageUrl" alt="" />
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 箭头按钮 -->
    <button v-if="banners.length > 1" class="banner-arrow banner-arrow-left" :class="{ visible: showArrows }" @click="prev">
      <el-icon :size="20"><ArrowLeft /></el-icon>
    </button>
    <button v-if="banners.length > 1" class="banner-arrow banner-arrow-right" :class="{ visible: showArrows }" @click="next">
      <el-icon :size="20"><ArrowRight /></el-icon>
    </button>

    <!-- 圆点指示器 -->
    <div v-if="banners.length > 1" class="banner-dots">
      <button
        v-for="(b, i) in banners"
        :key="i"
        class="banner-dot"
        :class="{ active: i === realIndex }"
        @click="goTo(i)"
      />
    </div>
  </div>

  <!-- 无 Banner 时的默认占位 -->
  <div v-else class="home-banner banner-empty">
    <div class="banner-empty-content">
      <h1>欢迎来到EduStar</h1>
      <p>开启你的编程学习之旅</p>
    </div>
  </div>
</template>

<style scoped>
.home-banner {
  position: relative;
  width: 100%;
  height: 400px;
  border-radius: var(--radius-card);
  overflow: hidden;
  margin-bottom: 24px;
}

/* ========== 轨道 ========== */
.banner-track {
  display: flex;
  height: 100%;
  will-change: transform;
}

.banner-slide {
  flex: 0 0 100%;
  height: 100%;
  cursor: pointer;
}

.banner-overlay {
  width: 100%;
  height: 100%;
  background: linear-gradient(90deg, rgba(0,0,0,0.35) 0%, rgba(0,0,0,0.05) 60%);
}

/* ========== 内容层 ========== */
.banner-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 100%;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 80px;
}

.banner-text {
  flex: 1;
  z-index: 1;
  color: #fff;
}

.banner-title {
  font-size: 38px;
  font-weight: 700;
  margin: 0 0 16px;
  line-height: 1.2;
  letter-spacing: 1px;
}

.banner-subtitle {
  font-size: 18px;
  margin: 0 0 28px;
  opacity: 0.9;
  line-height: 1.6;
}

.banner-cta {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 12px 32px;
  font-size: 16px;
  font-weight: 500;
  color: #fff;
  background: rgba(255,255,255,0.2);
  border: 1px solid rgba(255,255,255,0.4);
  border-radius: 50px;
  cursor: pointer;
  transition: all 0.3s ease;
  backdrop-filter: blur(4px);
}

.banner-cta:hover {
  background: rgba(255,255,255,0.35);
  transform: translateX(4px);
}

.cta-arrow {
  transition: transform 0.3s ease;
}

.banner-cta:hover .cta-arrow {
  transform: translateX(3px);
}

.banner-image {
  flex-shrink: 0;
  width: 360px;
  height: 260px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.banner-image img {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
}

/* ========== 箭头 ========== */
.banner-arrow {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: rgba(255,255,255,0.2);
  backdrop-filter: blur(8px);
  border: 1px solid rgba(255,255,255,0.3);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  opacity: 0;
  transition: opacity 0.3s ease, background 0.3s ease;
  z-index: 10;
}

.banner-arrow.visible {
  opacity: 1;
}

.banner-arrow:hover {
  background: rgba(255,255,255,0.4);
}

.banner-arrow-left { left: 24px; }
.banner-arrow-right { right: 24px; }

/* ========== 圆点指示器 ========== */
.banner-dots {
  position: absolute;
  bottom: 20px;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  gap: 10px;
  z-index: 10;
}

.banner-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: rgba(255,255,255,0.4);
  border: none;
  cursor: pointer;
  transition: all 0.3s ease;
  padding: 0;
}

.banner-dot.active {
  background: #fff;
  transform: scale(1.4);
}

.banner-dot:hover {
  background: rgba(255,255,255,0.7);
}

/* ========== 空状态 ========== */
.banner-empty {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  display: flex;
  align-items: center;
  justify-content: center;
}

.banner-empty-content {
  text-align: center;
  color: #fff;
}

.banner-empty-content h1 {
  font-size: 36px;
  font-weight: 700;
  margin: 0 0 12px;
}

.banner-empty-content p {
  font-size: 18px;
  opacity: 0.85;
  margin: 0;
}

/* ========== 响应式 ========== */
@media (max-width: 768px) {
  .home-banner {
    height: 300px;
  }

  .banner-content {
    padding: 0 24px;
  }

  .banner-title {
    font-size: 24px;
  }

  .banner-subtitle {
    font-size: 14px;
  }

  .banner-image {
    display: none;
  }
}
</style>
