<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import request from '@/shared/utils/request'
import SlideAuthPage from '@/shared/components/SlideAuthPage.vue'

const router = useRouter()
const auth = useAuthStore()
const loginLoading = ref(false)
const registerLoading = ref(false)
const sendingCode = ref(false)
const countdown = ref(0)
const captchaImage = ref('')
const captchaKey = ref('')
let timer = null

async function loadCaptcha() {
  try {
    const data = await auth.fetchCaptcha()
    captchaImage.value = data.captchaImage
    captchaKey.value = data.captchaKey
  } catch { /* 忽略 */ }
}

loadCaptcha()

function startCountdown() {
  countdown.value = 300
  sendingCode.value = true
  timer = setInterval(() => {
    countdown.value--
    if (countdown.value <= 0) {
      clearInterval(timer)
      sendingCode.value = false
    }
  }, 1000)
}

async function handleSendCode(email) {
  if (!email) {
    ElMessage.warning('请先输入邮箱')
    return
  }
  sendingCode.value = true
  try {
    await request.post('/auth/send-verify-code', { email, purpose: 'REGISTER' })
    ElMessage.success('验证码已发送')
    startCountdown()
  } catch {
    sendingCode.value = false
  }
}

async function handleLogin({ account, password, captchaCode }) {
  if (!account || !password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  if (!captchaCode) {
    ElMessage.warning('请输入图形验证码')
    return
  }
  loginLoading.value = true
  try {
    await auth.login({ account, password, captchaKey: captchaKey.value, captchaCode }, 'student')
    ElMessage.success('登录成功')
    router.push('/student/home')
  } catch {
    loadCaptcha()
  } finally {
    loginLoading.value = false
  }
}

async function handleRegister(form) {
  const { email, verifyCode, password, confirmPassword, realName, major } = form
  if (!email || !verifyCode || !password || !confirmPassword || !realName || !major) {
    ElMessage.warning('请填写所有必填项')
    return
  }
  if (password !== confirmPassword) {
    ElMessage.warning('两次密码输入不一致')
    return
  }
  if (password.length < 6 || password.length > 16) {
    ElMessage.warning('密码长度需为 6-16 位')
    return
  }

  registerLoading.value = true
  try {
    await request.post('/auth/student/register', { email, verifyCode, password, confirmPassword, realName, major })
    ElMessage.success('注册成功，请登录')
  } catch {
    // 错误由拦截器处理
  } finally {
    registerLoading.value = false
  }
}
</script>

<template>
  <SlideAuthPage
    mode="student"
    :login-loading="loginLoading"
    :register-loading="registerLoading"
    :sending-code="sendingCode"
    :countdown="countdown"
    :captcha-image="captchaImage"
    @login="handleLogin"
    @register="handleRegister"
    @send-code="handleSendCode"
    @refresh-captcha="loadCaptcha"
  />
</template>
