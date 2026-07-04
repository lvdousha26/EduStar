<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()
const loading = ref(false)
const form = reactive({ account: '', password: '' })

async function handleLogin() {
  if (!form.account || !form.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  loading.value = true
  try {
    await auth.login(form, 'admin')
    ElMessage.success('登录成功')
    router.push('/admin/dashboard')
  } catch {
    // 错误由 request 拦截器处理
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <div class="login-card">
      <h2 class="card-title">管理端登录</h2>
      <p class="card-subtitle">请使用教师账号登录</p>
      <div class="form-placeholder">
        <el-input v-model="form.account" placeholder="用户名" />
        <el-input v-model="form.password" placeholder="密码" type="password" show-password @keyup.enter="handleLogin" />
        <el-button type="primary" :loading="loading" style="width: 100%" @click="handleLogin">登 录</el-button>
      </div>
      <p class="hint">学生请前往 <a href="/student/login">学生端</a></p>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #e8f0fe 0%, #f5f6f8 50%, #e3edf7 100%);
}

.login-card {
  width: 400px;
  background: #fff;
  border-radius: var(--radius-card);
  padding: 40px 36px;
  box-shadow: var(--shadow-card);
  border: 1px solid var(--color-border);
}

.card-title {
  font-size: 24px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin-bottom: 8px;
}

.card-subtitle {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin-bottom: 28px;
}

.form-placeholder {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.hint {
  margin-top: 20px;
  text-align: center;
  font-size: 13px;
  color: var(--color-text-secondary);
}

.hint a {
  color: var(--color-primary);
}
</style>
