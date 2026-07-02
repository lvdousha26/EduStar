<script setup>
defineEmits(['toggle'])
</script>

<template>
  <h2 class="card-title">学生注册</h2>
  <p class="card-subtitle">加入智慧教育，开启学习之旅</p>
  <!-- TODO: A 填充注册表单 -->
  <div class="form-placeholder">
    <el-input placeholder="邮箱" disabled />
    <div class="verify-row">
      <el-input placeholder="验证码" disabled />
      <el-button disabled>获取验证码</el-button>
    </div>
    <el-input placeholder="密码" type="password" disabled />
    <el-input placeholder="确认密码" type="password" disabled />
    <el-input placeholder="姓名" disabled />
    <el-select placeholder="专业" disabled style="width: 100%" />
    <el-button type="primary" disabled style="width: 100%">注 册</el-button>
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
