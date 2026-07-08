<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import request from '@/shared/utils/request'

const filters = reactive({
  orderNo: '',
  status: null,
})

const tableData = ref([])
const loading = ref(false)
const pagination = reactive({
  pageNo: 1,
  pageSize: 10,
  total: 0,
})

const statusOptions = [
  { label: '全部', value: null },
  { label: '已支付', value: 1 },
  { label: '待支付', value: 0 },
]

const statusTagMap = {
  0: { type: 'warning', label: '待支付' },
  1: { type: 'success', label: '已支付' },
}

async function fetchData() {
  loading.value = true
  try {
    const params = {
      page: pagination.pageNo,
      size: pagination.pageSize,
    }
    if (filters.orderNo) params.orderNo = filters.orderNo
    if (filters.status !== null && filters.status !== '') params.status = filters.status

    const res = await request.get('/admin/ai/orders', { params })
    tableData.value = res.data.records ?? res.data.list ?? []
    pagination.total = res.data.total ?? 0
  } catch {
    ElMessage.error('加载订单列表失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.pageNo = 1
  fetchData()
}

function handleReset() {
  filters.orderNo = ''
  filters.status = null
  pagination.pageNo = 1
  fetchData()
}

function handlePageChange(page) {
  pagination.pageNo = page
  fetchData()
}

function handleSizeChange(size) {
  pagination.pageSize = size
  pagination.pageNo = 1
  fetchData()
}

function formatAmount(row) {
  return row.amount != null ? `¥${Number(row.amount).toFixed(2)}` : '¥9.90'
}

function formatTime(time) {
  if (!time) return '-'
  return time.replace('T', ' ').substring(0, 19)
}

onMounted(fetchData)
</script>

<template>
  <div class="orders-page">
    <div class="glass-card page-hero">
      <div>
        <h1>订单管理</h1>
        <p>查看和管理学生的 AI 功能解锁订单</p>
      </div>
    </div>

    <div class="glass-card filter-bar">
      <div class="filter-left">
        <el-input
          v-model="filters.orderNo"
          placeholder="搜索订单号"
          clearable
          style="width: 220px"
          @keyup.enter="handleSearch"
        />
        <el-select
          v-model="filters.status"
          placeholder="支付状态"
          clearable
          style="width: 140px"
        >
          <el-option
            v-for="opt in statusOptions"
            :key="opt.value"
            :label="opt.label"
            :value="opt.value"
          />
        </el-select>
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </div>
    </div>

    <div class="glass-card table-card">
      <el-table
        v-loading="loading"
        :data="tableData"
        stripe
        size="default"
        style="width: 100%"
      >
        <el-table-column prop="orderNo" label="订单号" min-width="200" show-overflow-tooltip />
        <el-table-column prop="userId" label="用户ID" width="100" align="center" />
        <el-table-column prop="productName" label="商品名称" width="120" />
        <el-table-column label="金额" width="100" align="center">
          <template #default="{ row }">{{ formatAmount(row) }}</template>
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
            <span v-else>{{ row.status }}</span>
          </template>
        </el-table-column>
        <el-table-column label="支付时间" width="180" align="center">
          <template #default="{ row }">{{ formatTime(row.payTime) }}</template>
        </el-table-column>
        <el-table-column label="创建时间" width="180" align="center">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap" v-if="pagination.total > 0">
        <el-pagination
          background
          layout="total, sizes, prev, pager, next"
          :total="pagination.total"
          :page-size="pagination.pageSize"
          :current-page="pagination.pageNo"
          :page-sizes="[10, 20, 50]"
          @current-change="handlePageChange"
          @size-change="handleSizeChange"
        />
      </div>

      <div v-if="!loading && tableData.length === 0" class="table-empty">
        <span>暂无订单数据</span>
      </div>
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

.filter-bar {
  padding: 16px 20px;
  margin-bottom: 16px;
}

.filter-left {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.table-card {
  padding: 20px 24px 24px;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.table-empty {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 48px 0;
  color: var(--color-text-secondary);
  font-size: 14px;
}
</style>
