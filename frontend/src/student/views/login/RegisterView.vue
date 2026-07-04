<script setup>
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/shared/utils/request'

const emit = defineEmits(['toggle'])

const loading = ref(false)
const sendingCode = ref(false)
const countdown = ref(0)
let timer = null

const form = reactive({
  email: '',
  verifyCode: '',
  password: '',
  confirmPassword: '',
  realName: '',
  major: '',
})

const majors = [
  '计算机科学与技术',
  '软件工程',
  '网络工程',
  '信息安全',
  '数据科学与大数据技术',
  '人工智能',
  '物联网工程',
  '数字媒体技术',
  '通信工程',
  '电子信息工程',
  '自动化',
  '信息与计算科学',
]

function startCountdown() {
  countdown.value = 60
  sendingCode.value = true
  timer = setInterval(() => {
    countdown.value--
    if (countdown.value <= 0) {
      clearInterval(timer)
      sendingCode.value = false
    }
  }, 1000)
}

async function sendCode() {
  if (!form.email) {
    ElMessage.warning('请先输入邮箱')
    return
  }
  try {
    await request.post('/auth/send-verify-code', { email: form.email, purpose: 'REGISTER' })
    ElMessage.success('验证码已发送')
    startCountdown()
  } catch {
    // 错误由拦截器处理
  }
}

async function handleRegister() {
  if (!form.email || !form.verifyCode || !form.password || !form.confirmPassword || !form.realName || !form.major) {
    ElMessage.warning('请填写所有必填项')
    return
  }
  if (form.password !== form.confirmPassword) {
    ElMessage.warning('两次密码输入不一致')
    return
  }
  if (form.password.length < 6 || form.password.length > 16) {
    ElMessage.warning('密码长度需为 6-16 位')
    return
  }

  loading.value = true
  try {
    await request.post('/auth/student/register', form)
    ElMessage.success('注册成功，请登录')
    emit('toggle')
  } catch {
    // 错误由拦截器处理
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <h2 class="card-title">学生注册</h2>
  <p class="card-subtitle">加入 EduStar，开启学习之旅</p>
  <div class="form-placeholder">
    <el-input v-model="form.email" placeholder="邮箱" />
    <div class="verify-row">
      <el-input v-model="form.verifyCode" placeholder="验证码" maxlength="6" />
      <el-button :disabled="sendingCode" @click="sendCode">
        {{ sendingCode ? `${countdown}s` : '获取验证码' }}
      </el-button>
    </div>
    <el-input v-model="form.password" placeholder="密码" type="password" show-password />
    <el-input v-model="form.confirmPassword" placeholder="确认密码" type="password" show-password />
    <el-input v-model="form.realName" placeholder="姓名" />
    <el-select v-model="form.major" placeholder="专业" style="width: 100%">
      <el-option v-for="m in majors" :key="m" :label="m" :value="m" />
    </el-select>
    <el-button type="primary" :loading="loading" style="width: 100%" @click="handleRegister">
      注 册
    </el-button>
  </div>
  <p class="toggle-link">
    已有账号？<span class="link" @click="$emit('toggle')">去登录 ←</span>
  </p>
</template>

<style scoped>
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

.verify-row {
  display: flex;
  gap: 8px;
}

.verify-row .el-input {
  flex: 1;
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
