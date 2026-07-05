<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import SlideAuthPage from '@/shared/components/SlideAuthPage.vue'

const router = useRouter()
const auth = useAuthStore()
const loginLoading = ref(false)

async function handleLogin({ account, password }) {
  if (!account || !password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  loginLoading.value = true
  try {
    await auth.login({ account, password }, 'admin')
    ElMessage.success('登录成功')
    router.push('/admin/dashboard')
  } catch {
    // 错误由拦截器处理
  } finally {
    loginLoading.value = false
  }
}
</script>

<template>
  <SlideAuthPage
    mode="admin"
    :login-loading="loginLoading"
    @login="handleLogin"
  />
</template>
