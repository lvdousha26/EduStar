<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import SlideAuthPage from '@/shared/components/SlideAuthPage.vue'

const router = useRouter()
const auth = useAuthStore()

const loginLoading = ref(false)
const registerLoading = ref(false)
const sendingCode = ref(false)
const countdown = ref(0)
const captchaImage = ref('')
const captchaKey = ref('')
let countdownTimer = null

async function loadCaptcha() {
  try {
    const data = await auth.fetchCaptcha()
    captchaImage.value = data.captchaImage
    captchaKey.value = data.captchaKey
  } catch { /* 忽略 */ }
}

loadCaptcha()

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
    await auth.login({ account, password, captchaKey: captchaKey.value, captchaCode }, 'admin')
    ElMessage.success('登录成功')
    router.push('/admin/dashboard')
  } catch {
    loadCaptcha()
  } finally {
    loginLoading.value = false
  }
}

async function handleRegister({ email, verifyCode, password, confirmPassword, realName, subject }) {
  if (!subject) {
    ElMessage.warning('请选择学科')
    return
  }
  registerLoading.value = true
  try {
    await auth.registerTeacher({ email, verifyCode, password, confirmPassword, realName, subject })
    ElMessage.success('注册成功，请登录')
  } catch {
    // 错误由拦截器处理
  } finally {
    registerLoading.value = false
  }
}

async function handleSendCode(email) {
  if (!email) {
    ElMessage.warning('请输入邮箱')
    return
  }
  sendingCode.value = true
  try {
    await auth.sendVerifyCode(email, 'TEACHER_REGISTER')
    ElMessage.success('验证码已发送')
    countdown.value = 300
    countdownTimer = setInterval(() => {
      countdown.value--
      if (countdown.value <= 0) {
        clearInterval(countdownTimer)
        countdownTimer = null
        sendingCode.value = false
      }
    }, 1000)
  } catch {
    sendingCode.value = false
  }
}

function handleTogglePanel() {
  if (countdownTimer) {
    clearInterval(countdownTimer)
    countdownTimer = null
    countdown.value = 0
  }
}
</script>

<template>
  <SlideAuthPage
    mode="admin"
    :login-loading="loginLoading"
    :register-loading="registerLoading"
    :sending-code="sendingCode"
    :countdown="countdown"
    :captcha-image="captchaImage"
    @login="handleLogin"
    @register="handleRegister"
    @send-code="handleSendCode"
    @toggle-panel="handleTogglePanel"
    @refresh-captcha="loadCaptcha"
  />
</template>
