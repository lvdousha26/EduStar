<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import request from '@/shared/utils/request'

const inviteCode = ref('')
const joining = ref(false)
const myClasses = ref([])
const loading = ref(false)

async function fetchMyClasses() {
  loading.value = true
  try {
    const res = await request.get('/classes/my')
    myClasses.value = res.data || []
  } catch { myClasses.value = [] }
  finally { loading.value = false }
}

async function handleJoin() {
  const code = inviteCode.value.trim()
  if (!code || code.length !== 6) {
    ElMessage.warning('请输入6位邀请码')
    return
  }
  joining.value = true
  try {
    const res = await request.post('/classes/join', { inviteCode: code })
    ElMessage.success(`成功加入「${res.data.className}」`)
    inviteCode.value = ''
    fetchMyClasses()
  } catch { }
  finally { joining.value = false }
}

onMounted(fetchMyClasses)
</script>

<template>
  <div class="page-container">
    <h2>加入班级</h2>

    <div class="glass-card join-card">
      <p class="join-hint">输入教师提供的6位邀请码加入班级</p>
      <div class="join-input-row">
        <el-input v-model="inviteCode" placeholder="输入6位邀请码" maxlength="6"
          style="width: 200px; font-size: 20px; letter-spacing: 8px; text-align: center;"
          @keyup.enter="handleJoin" />
        <el-button type="primary" :icon="Plus" :loading="joining" @click="handleJoin">
          加入班级
        </el-button>
      </div>
    </div>

    <div class="glass-card my-classes" v-loading="loading" style="margin-top: 24px;">
      <h3 style="margin: 0 0 16px 0;">我的班级</h3>
      <div v-if="myClasses.length === 0" style="text-align: center; color: var(--color-text-secondary); padding: 24px 0;">
        暂未加入任何班级
      </div>
      <div v-else class="class-list">
        <div v-for="uc in myClasses" :key="uc.classId" class="class-item">
          <span class="class-name">{{ uc.className }}</span>
          <span class="class-course">{{ uc.courseName }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.page-container { padding: 24px; max-width: 600px; margin: 0 auto; }
.page-container h2 { font-size: 20px; font-weight: 600; margin-bottom: 20px; color: var(--color-text-primary); }

.join-card { padding: 24px; text-align: center; }
.join-hint { font-size: 14px; color: var(--color-text-secondary); margin-bottom: 16px; }
.join-input-row { display: flex; gap: 12px; justify-content: center; align-items: center; }

.my-classes { padding: 20px; }
.class-list { display: flex; flex-direction: column; gap: 8px; }
.class-item { display: flex; justify-content: space-between; align-items: center; padding: 10px 14px;
  border-radius: 8px; background: rgba(64,158,255,0.04); }
.class-name { font-weight: 600; color: var(--color-text-primary); }
.class-course { font-size: 13px; color: var(--color-text-secondary); }
</style>
