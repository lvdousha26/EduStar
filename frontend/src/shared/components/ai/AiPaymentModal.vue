<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useAiStore } from '@/stores/ai'

const store = useAiStore()
const visible = ref(false)
const paying = ref(false)

function open() {
  visible.value = true
}

function close() {
  visible.value = false
  paying.value = false
}

async function confirmPay() {
  paying.value = true
  try {
    await store.unlockFlow()
    visible.value = false
    paying.value = false
  } catch {
    paying.value = false
    ElMessage.error('支付失败，请重试')
  }
}

defineExpose({ open, close })
</script>

<template>
  <el-dialog
    v-model="visible"
    title="解锁 AI 助学功能"
    width="420px"
    :close-on-click-modal="false"
    :close-on-press-escape="false"
    center
  >
    <div class="pay-content">
      <div class="pay-icon">🤖</div>
      <div class="pay-info">
        <div class="pay-product">AI 助学助手</div>
        <div class="pay-desc">无限次 AI 对话 · 智能解题引导 · 划词解释</div>
        <div class="pay-price"><span class="price-symbol">¥</span>9.90</div>
      </div>
    </div>

    <template #footer>
      <el-button @click="close" :disabled="paying">取消</el-button>
      <el-button type="primary" @click="confirmPay" :loading="paying">
        {{ paying ? '支付中...' : '确认支付' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.pay-content {
  text-align: center;
  padding: 20px 0;
}

.pay-icon {
  font-size: 48px;
  margin-bottom: 16px;
}

.pay-product {
  font-size: 18px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin-bottom: 8px;
}

.pay-desc {
  font-size: 13px;
  color: var(--color-text-secondary);
  margin-bottom: 16px;
}

.pay-price {
  font-size: 32px;
  font-weight: 700;
  color: #e6a23c;
}

.price-symbol {
  font-size: 18px;
}
</style>
