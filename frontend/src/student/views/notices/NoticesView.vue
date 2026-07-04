<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Bell, Clock } from '@element-plus/icons-vue'
import request from '@/shared/utils/request'

const announcements = ref([])
const loading = ref(false)
const total = ref(0)
const pagination = reactive({
  pageNo: 1,
  pageSize: 10,
})

const scopeTagMap = {
  'ALL': { type: '', label: '全校公告' },
  'CLASS': { type: 'warning', label: '班级公告' },
}

// 当前展开详情的公告ID
const expandedId = ref(null)

function toggleExpand(id) {
  expandedId.value = expandedId.value === id ? null : id
}

async function fetchAnnouncements() {
  loading.value = true
  try {
    const res = await request.get('/announcements', {
      params: {
        pageNo: pagination.pageNo,
        pageSize: pagination.pageSize,
      },
    })
    announcements.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

function handlePageChange(page) {
  pagination.pageNo = page
  fetchAnnouncements()
}

onMounted(() => {
  fetchAnnouncements()
})
</script>

<template>
  <div class="page-container">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon :size="22"><Bell /></el-icon>
        校园公告
      </h2>
      <span class="page-subtitle">共 {{ total }} 条公告</span>
    </div>

    <!-- 公告列表 -->
    <div v-loading="loading" class="notice-list">
      <div v-if="announcements.length === 0 && !loading" class="empty-state">
        <el-empty description="暂无公告" />
      </div>

      <div
        v-for="item in announcements"
        :key="item.id"
        class="glass-card notice-item"
        :class="{ expanded: expandedId === item.id }"
        @click="toggleExpand(item.id)"
      >
        <div class="notice-header">
          <div class="notice-title-row">
            <h3 class="notice-title">{{ item.title }}</h3>
            <el-tag
              :type="scopeTagMap[item.scope]?.type || 'info'"
              size="small"
              effect="plain"
            >
              {{ scopeTagMap[item.scope]?.label || item.scope }}
            </el-tag>
          </div>
          <div class="notice-meta">
            <span class="meta-time">
              <el-icon :size="14"><Clock /></el-icon>
              {{ item.createTime }}
            </span>
          </div>
        </div>

        <!-- 展开详情 -->
        <div v-if="expandedId === item.id" class="notice-body">
          <div class="notice-content" v-text="item.content" />
        </div>

        <div class="notice-toggle">
          <span>{{ expandedId === item.id ? '收起 ▲' : '展开详情 ▼' }}</span>
        </div>
      </div>
    </div>

    <!-- 分页 -->
    <div v-if="total > pagination.pageSize" class="pagination-wrapper">
      <el-pagination
        v-model:current-page="pagination.pageNo"
        :page-size="pagination.pageSize"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="handlePageChange"
      />
    </div>
  </div>
</template>

<style scoped>
.page-header {
  display: flex;
  align-items: baseline;
  gap: 12px;
  margin-bottom: 24px;
}

.page-title {
  font-size: 20px;
  font-weight: 600;
  color: var(--color-text-primary);
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0;
}

.page-subtitle {
  font-size: 14px;
  color: var(--color-text-secondary);
}

.notice-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.empty-state {
  padding: 60px 0;
}

.notice-item {
  padding: 20px 24px;
  cursor: pointer;
  transition: all var(--transition-normal);
}

.notice-item:hover {
  box-shadow: var(--shadow-card-hover, 0 6px 20px rgba(0, 0, 0, 0.1));
}

.notice-header {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.notice-title-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.notice-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
  flex: 1;
}

.notice-meta {
  display: flex;
  align-items: center;
  gap: 16px;
}

.meta-time {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  color: var(--color-text-secondary);
}

.notice-body {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid var(--color-border);
}

.notice-content {
  font-size: 14px;
  line-height: 1.8;
  color: var(--color-text-regular);
  white-space: pre-wrap;
  word-break: break-word;
}

.notice-toggle {
  margin-top: 12px;
  text-align: center;
  font-size: 13px;
  color: var(--color-primary);
  user-select: none;
}

.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 24px;
}
</style>
