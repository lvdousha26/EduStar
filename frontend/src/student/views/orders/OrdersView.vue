<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Money } from '@element-plus/icons-vue'
import request from '@/shared/utils/request'

const tableData = ref([])
const loading = ref(false)
const unlocking = ref(false)
const paying = ref(null)
const unlocked = ref(false)

const statusTagMap = {
  0: { type: 'warning', label: '待支付' },
  1: { type: 'success', label: '已支付' },
}

async function fetchStatus() {
  try {
    const res = await request.get('/ai/payment/status', { silent: true })
    unlocked.value = res.data === true || res.data?.unlocked === true
  } catch {
    unlocked.value = false
  }
}

async function fetchOrders() {
  loading.value = true
  try {
    const res = await request.get('/ai/payment/orders')
    tableData.value = res.data ?? []
  } catch {
    ElMessage.error('获取订单列表失败')
  } finally {
    loading.value = false
  }
}

async function handleCreateOrder() {
  unlocking.value = true
  try {
    await request.post('/ai/payment/create-order')
    ElMessage.success('订单创建成功')
    await fetchOrders()
  } catch {
    // 拦截器已提示
  } finally {
    unlocking.value = false
  }
}

async function handleMockPay(row) {
  paying.value = row.orderNo
  try {
    await request.post('/ai/payment/mock-pay', { orderNo: row.orderNo })
    ElMessage.success('支付成功，AI功能已解锁')
    await fetchOrders()
    await fetchStatus()
  } catch {
    // 拦截器已提示
  } finally {
    paying.value = null
  }
}

function formatTime(time) {
  if (!time) return '-'
  return time.replace('T', ' ').substring(0, 19)
}

onMounted(() => {
  fetchStatus()
  fetchOrders()
})
</script>

<template>
  <div class="orders-page">
    <div class="glass-card page-hero">
      <div>
        <h1>我的订单</h1>
        <p>管理 AI 助手功能的购买订单</p>
      </div>
      <div class="hero-actions">
        <el-tag v-if="unlocked" type="success" size="large">AI 已解锁</el-tag>
        <el-tag v-else type="info" size="large">AI 未解锁</el-tag>
        <el-button
          type="primary"
          :icon="Plus"
          :loading="unlocking"
          :disabled="unlocked"
          @click="handleCreateOrder"
        >
          创建订单（¥9.90）
        </el-button>
      </div>
    </div>

    <div class="glass-card table-card">
      <el-table
        v-loading="loading"
        :data="tableData"
        stripe
        size="default"
        empty-text="暂无订单记录"
      >
        <el-table-column prop="orderNo" label="订单号" min-width="200" show-overflow-tooltip />
        <el-table-column prop="productName" label="商品名称" width="120" />
        <el-table-column label="金额" width="100" align="center">
          <template #default="{ row }">
            ¥{{ row.amount != null ? Number(row.amount).toFixed(2) : '9.90' }}
          </template>
        </el-table-column>
        <el-table-column label="支付状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag
              v-if="statusTagMap[row.status]"
              :type="statusTagMap[row.status].type"
              size="small"
            >
              {{ statusTagMap[row.status].label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="支付时间" width="180" align="center">
          <template #default="{ row }">{{ formatTime(row.payTime) }}</template>
        </el-table-column>
        <el-table-column label="创建时间" width="180" align="center">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="100" align="center">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 0"
              type="primary"
              size="small"
              :icon="Money"
              :loading="paying === row.orderNo"
              @click="handleMockPay(row)"
            >
              模拟支付
            </el-button>
            <span v-else style="color: var(--color-text-secondary); font-size: 13px;">-</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<style scoped>
.orders-page {
  max-width: 1280px;
  margin: 0 auto;
  padding: 20px 24px 28px;
}

.page-hero {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 24px 28px;
  margin-bottom: 18px;
}

.page-hero h1 {
  margin: 0 0 8px;
  font-size: 28px;
  color: var(--color-text-primary);
}

.page-hero p {
  margin: 0;
  color: var(--color-text-secondary);
}

.hero-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.table-card {
  padding: 20px 24px 24px;
}
</style>
