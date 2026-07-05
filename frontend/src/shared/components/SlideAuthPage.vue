<script setup>
import { ref, reactive, computed } from 'vue'
import EduStarLogo from '@/shared/components/EduStarLogo.vue'

const props = defineProps({
  mode: { type: String, default: 'student' },
  loginLoading: { type: Boolean, default: false },
  registerLoading: { type: Boolean, default: false },
  sendingCode: { type: Boolean, default: false },
  countdown: { type: Number, default: 0 },
})

const emit = defineEmits([
  'login',
  'register',
  'sendCode',
  'togglePanel',
])

const isSignUp = ref(false)
const loginForm = reactive({ account: '', password: '' })
const registerForm = reactive({
  email: '',
  verifyCode: '',
  password: '',
  confirmPassword: '',
  realName: '',
  major: '',
})

const majors = [
  '计算机科学与技术', '软件工程', '网络工程', '信息安全',
  '数据科学与大数据技术', '人工智能', '物联网工程', '数字媒体技术',
  '通信工程', '电子信息工程', '自动化', '信息与计算科学',
]

const containerClass = computed(() => ({
  container: true,
  'right-panel-active': isSignUp.value,
}))

function togglePanel() {
  isSignUp.value = !isSignUp.value
  emit('togglePanel', isSignUp.value)
}

function handleLogin() {
  emit('login', { ...loginForm })
}

function handleRegister() {
  emit('register', { ...registerForm })
}

function handleSendCode() {
  emit('sendCode', registerForm.email)
}
</script>

<template>
  <div class="slide-auth-page">
    <!-- 背景装饰 -->
    <div class="background-shapes">
      <div class="shape shape-1" />
      <div class="shape shape-2" />
    </div>

    <!-- 主容器 -->
    <div :class="containerClass">
      <!-- 登录表单 -->
      <div class="form-container sign-in-container">
        <form @submit.prevent="handleLogin">
          <EduStarLogo :size="48" style="color: #3498db; margin-bottom: 8px;" />
          <h1>{{ mode === 'admin' ? '管理端登录' : '学生登录' }}</h1>
          <p>{{ mode === 'admin' ? '请使用教师账号登录' : '欢迎回到 EduStar 平台' }}</p>

          <input v-model="loginForm.account" type="text" placeholder="用户名 / 邮箱" required>
          <input v-model="loginForm.password" type="password" placeholder="密码" required>

          <button type="submit" :disabled="loginLoading">
            {{ loginLoading ? '登录中...' : '登 录' }}
          </button>

          <button v-if="mode !== 'admin'" type="button" class="mobile-toggle" @click="togglePanel">
            没有账号？去注册
          </button>

          <p class="switch-link" v-if="mode === 'student'">
            <router-link to="/admin/login">教师登录 →</router-link>
          </p>
          <p class="switch-link" v-else>
            <router-link to="/student/login">学生登录 →</router-link>
          </p>
        </form>
      </div>

      <!-- 注册表单 -->
      <div v-if="mode !== 'admin'" class="form-container sign-up-container">
        <form @submit.prevent="handleRegister">
          <EduStarLogo :size="48" style="color: #3498db; margin-bottom: 8px;" />
          <h1>学生注册</h1>
          <p>加入 EduStar，开启学习之旅</p>

          <input v-model="registerForm.email" type="email" placeholder="邮箱" required>
          <div class="verify-row">
            <input v-model="registerForm.verifyCode" type="text" placeholder="验证码" maxlength="6" required>
            <button type="button" class="code-btn" :disabled="sendingCode" @click="handleSendCode">
              {{ sendingCode ? `${countdown}s` : '获取验证码' }}
            </button>
          </div>
          <input v-model="registerForm.password" type="password" placeholder="密码 (6-16位)" required>
          <input v-model="registerForm.confirmPassword" type="password" placeholder="确认密码" required>
          <input v-model="registerForm.realName" type="text" placeholder="姓名" required>
          <select v-model="registerForm.major" required>
            <option value="" disabled>请选择专业</option>
            <option v-for="m in majors" :key="m" :value="m">{{ m }}</option>
          </select>

          <button type="submit" :disabled="registerLoading">
            {{ registerLoading ? '注册中...' : '注 册' }}
          </button>

          <button type="button" class="mobile-toggle" @click="togglePanel">
            已有账号？去登录
          </button>

          <p class="switch-link">
            <router-link to="/admin/login">教师登录 →</router-link>
          </p>
        </form>
      </div>

      <!-- 滑动覆盖层 -->
      <div v-if="mode !== 'admin'" class="overlay-container">
        <div class="overlay">
          <div class="overlay-panel overlay-left">
            <h1>欢迎回来!</h1>
            <p>已有账号，请点击下方按钮登录</p>
            <button class="ghost" @click="togglePanel">登录</button>
          </div>
          <div class="overlay-panel overlay-right">
            <h1>你好!</h1>
            <p>还没有账号？立即注册加入 EduStar 学习平台</p>
            <button class="ghost" @click="togglePanel">注册</button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
/* ===== 变量 ===== */
.slide-auth-page {
  --primary-gradient: linear-gradient(135deg, #3498db 0%, #8e44ad 100%);
  --text-dark: #2c3e50;
  --text-light: #7f8c8d;
  --white: #ffffff;
}

/* ===== 背景 ===== */
.slide-auth-page {
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background: #f4f7f6;
  overflow: hidden;
  position: relative;
}

.background-shapes {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: 0;
  overflow: hidden;
}

.shape {
  position: absolute;
  border-radius: 50%;
  filter: blur(80px);
  opacity: 0.4;
  animation: float 20s infinite alternate;
}

.shape-1 {
  width: 400px;
  height: 400px;
  background: #3498db;
  top: -100px;
  left: -100px;
}

.shape-2 {
  width: 500px;
  height: 500px;
  background: #8e44ad;
  bottom: -150px;
  right: -100px;
  animation-delay: -5s;
}

@keyframes float {
  0% { transform: translate(0, 0) scale(1); }
  100% { transform: translate(50px, 100px) scale(1.1); }
}

/* ===== 主容器 ===== */
.container {
  background-color: var(--white);
  border-radius: 24px;
  box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.15);
  position: relative;
  overflow: hidden;
  width: 850px;
  max-width: 95vw;
  min-height: 580px;
  z-index: 1;
}

/* ===== 表单容器 ===== */
.form-container {
  position: absolute;
  top: 0;
  height: 100%;
  transition: all 0.6s cubic-bezier(0.68, -0.55, 0.265, 1.55);
}

.sign-in-container {
  left: 0;
  width: 50%;
  z-index: 2;
}

.sign-up-container {
  left: 0;
  width: 50%;
  opacity: 0;
  z-index: 1;
}

form {
  background-color: var(--white);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  padding: 0 45px;
  height: 100%;
  text-align: center;
}

h1 {
  font-weight: 800;
  font-size: 2rem;
  margin-bottom: 8px;
  color: var(--text-dark);
}

p {
  font-size: 14px;
  color: var(--text-light);
  margin-bottom: 16px;
}

span {
  font-size: 13px;
  color: var(--text-light);
  margin-bottom: 12px;
}

/* ===== 输入框 ===== */
input, select {
  background-color: #f0f2f5;
  border: 2px solid transparent;
  padding: 12px 16px;
  margin: 6px 0;
  width: 100%;
  border-radius: 12px;
  font-size: 14px;
  font-family: inherit;
  transition: all 0.3s ease;
  box-sizing: border-box;
}

input:focus, select:focus {
  outline: none;
  background-color: #fff;
  border-color: #3498db;
  box-shadow: 0 0 0 4px rgba(52, 152, 219, 0.1);
}

select {
  cursor: pointer;
  appearance: none;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='12' height='12' viewBox='0 0 12 12'%3E%3Cpath fill='%237f8c8d' d='M6 8L1 3h10z'/%3E%3C/svg%3E");
  background-repeat: no-repeat;
  background-position: right 14px center;
  padding-right: 32px;
}

/* ===== 验证码行 ===== */
.verify-row {
  display: flex;
  gap: 8px;
  width: 100%;
}

.verify-row input {
  flex: 1;
}

.code-btn {
  white-space: nowrap;
  padding: 12px 12px;
  margin: 6px 0;
  font-size: 12px;
  border-radius: 12px;
  border: none;
  background: transparent;
  color: #3498db;
  cursor: pointer;
  font-weight: 600;
  transition: all 0.2s;
}

.code-btn:disabled {
  color: #999;
  cursor: not-allowed;
}

/* ===== 按钮 ===== */
button[type="submit"] {
  border-radius: 12px;
  border: none;
  background: var(--primary-gradient);
  color: #ffffff;
  font-size: 14px;
  font-weight: 700;
  padding: 13px 45px;
  margin-top: 14px;
  letter-spacing: 0.5px;
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
  box-shadow: 0 10px 20px -5px rgba(142, 68, 173, 0.4);
  width: 100%;
}

button[type="submit"]:hover {
  transform: translateY(-2px);
  box-shadow: 0 15px 25px -5px rgba(142, 68, 173, 0.5);
}

button[type="submit"]:active {
  transform: scale(0.96);
}

button[type="submit"]:disabled {
  opacity: 0.7;
  cursor: not-allowed;
  transform: none;
}

.switch-link {
  margin-top: 16px;
  text-align: center;
  font-size: 13px;
}

.switch-link a {
  color: #3498db;
  text-decoration: none;
  transition: color 0.2s;
}

.switch-link a:hover {
  color: #2980b9;
}

/* ===== 社交图标 ===== */
.social-container {
  margin: 12px 0;
  display: flex;
  justify-content: center;
  align-items: center;
}

.social-container a {
  border: 1px solid #ddd;
  border-radius: 12px;
  display: inline-flex;
  justify-content: center;
  align-items: center;
  margin: 0 8px;
  height: 42px;
  width: 42px;
  transition: all 0.3s ease;
  text-decoration: none;
}

.social-container a:hover {
  background: #f8f9fa;
  border-color: #3498db;
  transform: translateY(-3px);
  box-shadow: 0 5px 15px rgba(0, 0, 0, 0.05);
}

.social-container svg {
  width: 20px;
  height: 20px;
}

/* ===== 覆盖层 ===== */
.overlay-container {
  position: absolute;
  top: 0;
  left: 50%;
  width: 50%;
  height: 100%;
  overflow: hidden;
  transition: all 0.6s cubic-bezier(0.68, -0.55, 0.265, 1.55);
  z-index: 100;
}

.overlay {
  background: var(--primary-gradient);
  background-repeat: no-repeat;
  background-size: cover;
  color: #ffffff;
  position: relative;
  left: -100%;
  height: 100%;
  width: 200%;
  transform: translateX(0);
  transition: all 0.6s cubic-bezier(0.68, -0.55, 0.265, 1.55);
}

.overlay-panel {
  position: absolute;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  padding: 0 40px;
  text-align: center;
  top: 0;
  height: 100%;
  width: 50%;
  transform: translateX(0);
  transition: all 0.6s cubic-bezier(0.68, -0.55, 0.265, 1.55);
}

.overlay-left { transform: translateX(-20%); }
.overlay-right { right: 0; transform: translateX(0); }

.overlay h1 { color: #fff; margin-bottom: 12px; }
.overlay p { color: rgba(255, 255, 255, 0.8); font-size: 14px; margin-bottom: 24px; }

button.ghost {
  background: transparent;
  border: 2px solid #ffffff;
  border-radius: 12px;
  color: #fff;
  font-size: 14px;
  font-weight: 700;
  padding: 12px 45px;
  letter-spacing: 0.5px;
  cursor: pointer;
  transition: all 0.2s ease;
  box-shadow: none;
}

button.ghost:hover {
  background: rgba(255, 255, 255, 0.15);
  transform: translateY(-2px);
}

/* ===== 滑动动画 ===== */
.container.right-panel-active .sign-in-container { transform: translateX(100%); opacity: 0; }
.container.right-panel-active .sign-up-container { transform: translateX(100%); opacity: 1; z-index: 5; animation: show 0.6s; }
.container.right-panel-active .overlay-container { transform: translateX(-100%); }
.container.right-panel-active .overlay { transform: translateX(50%); }
.container.right-panel-active .overlay-left { transform: translateX(0); }
.container.right-panel-active .overlay-right { transform: translateX(20%); }

@keyframes show {
  0%, 49.99% { opacity: 0; z-index: 1; }
  50%, 100% { opacity: 1; z-index: 5; }
}

/* ===== 移动端 ===== */
.mobile-toggle { display: none; }

@media (max-width: 768px) {
  .container {
    width: 400px;
    min-height: 620px;
  }

  .overlay-container { display: none; }

  .form-container {
    width: 100% !important;
    padding: 0;
  }

  .sign-up-container {
    transform: translateX(100%);
  }

  .container.right-panel-active .sign-up-container {
    transform: translateX(0);
  }

  .container.right-panel-active .sign-in-container {
    transform: translateX(-100%);
  }

  .mobile-toggle {
    display: block !important;
    margin-top: 16px;
    background: transparent !important;
    color: var(--text-dark) !important;
    border: 1px solid #ddd !important;
    box-shadow: none !important;
    padding: 10px 20px !important;
    font-size: 13px !important;
    border-radius: 12px !important;
    cursor: pointer;
    width: 100%;
    font-weight: 500;
  }
}
</style>
