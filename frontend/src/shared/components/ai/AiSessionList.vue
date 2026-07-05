<script setup>
import { Plus, Delete } from '@element-plus/icons-vue'
import { ElMessageBox } from 'element-plus'
import { useAiStore } from '@/stores/ai'
import aiAvatar from '@/assets/AI头像.gif'

const store = useAiStore()
</script>

<template>
  <div class="session-list">
    <div class="session-header">
      <el-button class="new-session-btn" :icon="Plus" size="small" @click="store.createSession()">
        新建会话
      </el-button>
    </div>

    <div class="session-items">
      <div
        v-for="s in store.sessions"
        :key="s.id"
        class="session-item"
        :class="{ active: s.id === store.currentSessionId }"
        @click="store.switchSession(s.id)"
      >
        <img :src="aiAvatar" alt="AI" class="session-avatar" />
        <span class="session-title">{{ s.title }}</span>
        <el-button
          class="session-delete"
          :icon="Delete"
          size="small"
          text
          @click.stop="ElMessageBox.confirm('确定删除该会话？', '提示', { type: 'warning' }).then(() => store.deleteSession(s.id))"
        />
      </div>

      <div v-if="store.sessions.length === 0" class="session-empty">
        暂无会话，点击上方按钮创建
      </div>
    </div>

    <div v-if="store.currentSessionId" class="session-footer">
      <el-button
        type="danger"
        size="small"
        text
        @click="ElMessageBox.confirm('确定清空当前会话的所有消息？', '提示', { type: 'warning' }).then(() => store.clearMessages())"
      >
        清空对话
      </el-button>
    </div>
  </div>
</template>

<style scoped>
.session-list {
  display: flex;
  flex-direction: column;
  height: 100%;
  border-right: 1px solid var(--color-border);
  background: rgba(255, 255, 255, 0.4);
}

.session-header {
  padding: 12px;
}

.session-items {
  flex: 1;
  overflow-y: auto;
  padding: 0 8px;
}

.session-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 8px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.2s;
  margin-bottom: 2px;
  position: relative;
}

.session-item:hover {
  background: #f5f5f5;
}

.session-item.active {
  background: #f5f5f5;
}

.session-avatar {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
}

.session-title {
  flex: 1;
  font-size: 13px;
  color: var(--color-text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.session-delete {
  opacity: 0;
  transition: opacity 0.2s;
}

.session-item:hover .session-delete {
  opacity: 1;
}

.session-empty {
  padding: 24px 12px;
  text-align: center;
  color: var(--color-text-secondary);
  font-size: 13px;
}

.session-footer {
  padding: 12px;
  border-top: 1px solid var(--color-border);
}

.new-session-btn {
  width: 100%;
  background: #fff;
  border: 1px solid #ddd;
  color: #111;
  border-radius: 0.5rem;
  transition: background var(--transition-fast);
}

.new-session-btn:hover {
  background: #f5f5f5;
  border-color: #ccc;
}
</style>
