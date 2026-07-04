<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import RegisterView from './RegisterView.vue'

const router = useRouter()
const auth = useAuthStore()
const isLogin = ref(true)
const loading = ref(false)
const form = reactive({ account: '', password: '' })

function toggle() {
  isLogin.value = !isLogin.value
}

async function handleLogin() {
  if (!form.account || !form.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  loading.value = true
  try {
    await auth.login(form, 'student')
    ElMessage.success('登录成功')
    router.push('/student/home')
  } catch {
    // 错误由 request 拦截器处理
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <div class="cards-container">
      <div class="cards-track" :class="{ slid: !isLogin }">
        <!-- 登录卡片 -->
        <div class="auth-card">
          <h2 class="card-title">学生登录</h2>
          <p class="card-subtitle">欢迎回到 EduStar 平台</p>
          <div class="form-placeholder">
            <el-input v-model="form.account" placeholder="邮箱 / 用户名" />
            <el-input v-model="form.password" placeholder="密码" type="password" show-password @keyup.enter="handleLogin" />
            <el-button type="primary" :loading="loading" style="width: 100%" @click="handleLogin">登 录</el-button>
          </div>
          <p class="toggle-link">
            没有账号？<span class="link" @click="toggle">去注册 →</span>
          </p>
        </div>
        <!-- 注册卡片 -->
        <div class="auth-card">
          <RegisterView @toggle="toggle" />
        </div>
      </div>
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

.cards-container {
  width: 420px;
  overflow: hidden;
}

.cards-track {
  display: flex;
  width: 200%;
  transition: transform 0.5s cubic-bezier(0.4, 0, 0.2, 1);
  transform: translateX(0);
}

.cards-track.slid {
  transform: translateX(-50%);
}

.auth-card {
  width: 50%;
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

.toggle-link {
  margin-top: 24px;
  text-align: center;
  font-size: 13px;
  color: var(--color-text-secondary);
}

.link {
  color: var(--color-primary);
  cursor: pointer;
  margin-left: 4px;
  transition: color var(--transition-fast);
}

.link:hover {
  color: #337ecc;
}
</style>
