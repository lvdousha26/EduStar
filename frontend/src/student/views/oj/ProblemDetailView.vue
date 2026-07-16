<script setup>
import { ref, watch, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Back, Refresh } from '@element-plus/icons-vue'
import '@/shared/utils/monaco-setup'
import * as monaco from 'monaco-editor'
import { marked } from 'marked'
import DOMPurify from 'dompurify'
import request from '@/shared/utils/request'

const route = useRoute()
const router = useRouter()

const problem = ref(null)
const loading = ref(false)
const language = ref('CPP')
const editorContainer = ref(null)
let editor = null
const submitting = ref(false)
const submission = ref(null)
const pollTimer = ref(null)

const languageOptions = [
  { label: 'C++ (g++ -std=c++17)', value: 'CPP' },
  { label: 'C (gcc -std=c11)', value: 'C' },
]

const defaultCode = {
  CPP: '#include <stdio.h>\n\nint main() {\n    // your code here\n    return 0;\n}\n',
  C: '#include <stdio.h>\n\nint main() {\n    // your code here\n    return 0;\n}\n',
}

const sourceCode = ref(defaultCode.CPP)

const descriptionHtml = ref('')

const statusLabel = {
  PENDING: '等待中',
  COMPILING: '编译中',
  JUDGING: '判题中',
  AC: 'Accepted',
  WA: 'Wrong Answer',
  TLE: 'Time Limit Exceeded',
  MLE: 'Memory Limit Exceeded',
  RE: 'Runtime Error',
  CE: 'Compile Error',
  SystemError: '系统错误',
}

const statusTagType = {
  PENDING: 'info',
  COMPILING: 'info',
  JUDGING: 'warning',
  AC: 'success',
  WA: 'danger',
  TLE: 'warning',
  MLE: 'warning',
  RE: 'danger',
  CE: 'danger',
  SystemError: 'danger',
}

const judgeDetails = ref([])
const showDetail = ref(false)

function difficultyLabel(d) {
  const map = { EASY: '简单', MEDIUM: '中等', HARD: '困难' }
  return map[d] || d
}

function difficultyTagType(d) {
  return d === 'EASY' ? 'success' : d === 'MEDIUM' ? 'warning' : 'danger'
}

// ==================== 数据加载 ====================

async function fetchProblem() {
  loading.value = true
  try {
    const res = await request.get(`/student/oj/problems/${route.params.problemId}`, { silent: true })
    problem.value = res.data
    if (problem.value.description) {
      descriptionHtml.value = DOMPurify.sanitize(marked.parse(problem.value.description))
    }
  } catch {
    ElMessage.error('获取题目信息失败')
  } finally {
    loading.value = false
  }
}

// ==================== Monaco 编辑器 ====================

function initEditor() {
  if (!editorContainer.value) return
  editor = monaco.editor.create(editorContainer.value, {
    value: sourceCode.value,
    language: 'cpp',
    theme: 'vs-dark',
    fontSize: 14,
    lineNumbers: 'on',
    minimap: { enabled: false },
    automaticLayout: true,
    scrollBeyondLastLine: false,
    tabSize: 4,
    insertSpaces: true,
  })

  editor.addCommand(monaco.KeyMod.Alt | monaco.KeyCode.Enter, () => {
    handleSubmit()
  })

  editor.onDidChangeModelContent(() => {
    sourceCode.value = editor.getValue()
  })
}

function disposeEditor() {
  if (editor) {
    editor.dispose()
    editor = null
  }
}

// ==================== 提交判题 ====================

async function handleSubmit() {
  if (!sourceCode.value.trim()) {
    ElMessage.warning('请输入代码')
    return
  }
  submitting.value = true
  submission.value = null
  judgeDetails.value = []
  showDetail.value = false

  try {
    const res = await request.post(`/student/oj/problems/${route.params.problemId}/submit`, {
      sourceCode: sourceCode.value,
      language: language.value,
    })
    submission.value = res.data
    startPolling(res.data.id)
  } catch {
    submitting.value = false
  }
}

function startPolling(submissionId) {
  stopPolling()
  pollTimer.value = setInterval(async () => {
    try {
      const res = await request.get(`/student/oj/submissions/${submissionId}`)
      submission.value = res.data
      const status = res.data.status
      if (status !== 'PENDING' && status !== 'COMPILING' && status !== 'JUDGING') {
        submitting.value = false
        stopPolling()
        if (res.data.judgeResult) {
          try {
            judgeDetails.value = JSON.parse(res.data.judgeResult)
            showDetail.value = true
          } catch { /* ignore parse error */ }
        }
      }
    } catch {
      submitting.value = false
      stopPolling()
    }
  }, 1500)
}

function stopPolling() {
  if (pollTimer.value) {
    clearInterval(pollTimer.value)
    pollTimer.value = null
  }
}

function handleReset() {
  sourceCode.value = defaultCode[language.value]
  if (editor) {
    editor.setValue(sourceCode.value)
  }
  submission.value = null
  judgeDetails.value = []
  showDetail.value = false
}

function goBack() {
  router.push('/student/oj')
}

// ==================== 语言切换 ====================

watch(language, (lang) => {
  handleReset()
  if (editor) {
    monaco.editor.setModelLanguage(editor.getModel(), lang === 'CPP' ? 'cpp' : 'c')
  }
})

onMounted(() => {
  fetchProblem().then(() => {
    nextTick(() => initEditor())
  })
})

onUnmounted(() => {
  disposeEditor()
  stopPolling()
})
</script>

<template>
  <div class="oj-playground">
    <!-- 顶栏 -->
    <div class="playground-header glass-card">
      <el-button :icon="Back" text @click="goBack">返回</el-button>
      <span class="header-title">{{ problem?.title || '加载中...' }}</span>
      <div class="header-meta" v-if="problem">
        <el-tag :type="difficultyTagType(problem.difficulty)" size="small">
          {{ difficultyLabel(problem.difficulty) }}
        </el-tag>
        <span style="font-size:13px;color:var(--color-text-secondary)">
          时间限制: {{ problem.timeLimitMs }}ms | 内存限制: {{ Math.round(problem.memoryLimitKb / 1024) }}MB
        </span>
      </div>
    </div>

    <!-- 主体：左右分屏 -->
    <div class="playground-body">
      <!-- 左面板：题目描述 -->
      <div class="panel-left">
        <div class="panel-scroll" v-loading="loading">
          <div v-if="problem">
            <div class="problem-desc" v-html="descriptionHtml" />

            <div v-if="problem.inputDescription" class="problem-section">
              <h4>输入格式</h4>
              <p>{{ problem.inputDescription }}</p>
            </div>

            <div v-if="problem.outputDescription" class="problem-section">
              <h4>输出格式</h4>
              <p>{{ problem.outputDescription }}</p>
            </div>

            <div v-if="problem.hint" class="problem-section">
              <h4>提示</h4>
              <div v-html="DOMPurify.sanitize(marked.parse(problem.hint))" />
            </div>

            <div v-if="problem.source" class="problem-section">
              <h4>来源</h4>
              <p>{{ problem.source }}</p>
            </div>
          </div>
        </div>
      </div>

      <!-- 右面板：编辑器 + 提交 -->
      <div class="panel-right">
        <!-- 工具栏 -->
        <div class="editor-toolbar">
          <el-select v-model="language" size="small" style="width: 180px">
            <el-option v-for="o in languageOptions" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
          <div class="toolbar-actions">
            <span class="shortcut-hint">Alt+Enter 提交</span>
            <el-button size="small" :icon="Refresh" @click="handleReset">重置</el-button>
            <el-button
              type="success"
              size="small"
              :loading="submitting"
              @click="handleSubmit"
            >
              {{ submitting ? '判题中...' : '提交代码' }}
            </el-button>
          </div>
        </div>

        <!-- Monaco 编辑器 -->
        <div ref="editorContainer" class="editor-container" />

        <!-- 判题结果 -->
        <div v-if="submission" class="judge-result">
          <el-alert
            :title="statusLabel[submission.status]"
            :type="statusTagType[submission.status]"
            :closable="false"
            show-icon
          >
            <template v-if="submission.status === 'CE' || submission.status === 'SystemError'" #default>
              <pre class="compile-error">{{ submission.compileError }}</pre>
            </template>
            <template v-else-if="submission.status !== 'PENDING' && submission.status !== 'COMPILING' && submission.status !== 'JUDGING'" #default>
              <span v-if="submission.timeUsedMs != null">耗时 {{ submission.timeUsedMs }}ms</span>
              <span v-if="submission.memoryUsedKb != null" style="margin-left: 12px">
                内存 {{ Math.round(submission.memoryUsedKb / 1024) }}MB
              </span>
            </template>
          </el-alert>

          <!-- 测试点详情 -->
          <div v-if="showDetail && judgeDetails.length" class="judge-details">
            <div
              v-for="d in judgeDetails"
              :key="d.testCaseId"
              class="test-point"
              :class="d.status"
            >
              <span class="tp-label">测试点 #{{ d.testCaseId }}</span>
              <el-tag :type="statusTagType[d.status]" size="small">{{ d.status }}</el-tag>
              <span v-if="d.timeMs" class="tp-meta">{{ d.timeMs }}ms</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.oj-playground {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 60px);
  overflow: hidden;
}

/* 顶栏 */
.playground-header {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 10px 20px;
  margin: 12px 12px 0;
  border-radius: var(--radius-card);
  flex-shrink: 0;
}

.header-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
}

.header-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-left: auto;
}

/* 主体 */
.playground-body {
  display: flex;
  flex: 1;
  overflow: hidden;
  padding: 12px;
  gap: 12px;
}

/* 左面板 */
.panel-left {
  width: 45%;
  min-width: 300px;
  background: var(--bg-card);
  backdrop-filter: var(--blur);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-card);
  overflow: hidden;
}

.panel-scroll {
  height: 100%;
  overflow-y: auto;
  padding: 20px 24px;
}

/* 右面板 */
.panel-right {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
  gap: 8px;
}

.editor-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 16px;
  background: var(--bg-card);
  backdrop-filter: var(--blur);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-card);
  flex-shrink: 0;
}

.toolbar-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-left: auto;
}

.shortcut-hint {
  font-size: 12px;
  color: var(--color-text-secondary);
  margin-right: 8px;
}

.editor-container {
  flex: 1;
  border-radius: var(--radius-card);
  overflow: hidden;
  border: 1px solid var(--color-border);
}

/* 判题结果 */
.judge-result {
  max-height: 200px;
  overflow-y: auto;
  flex-shrink: 0;
}

.compile-error {
  font-family: 'Consolas', 'Monaco', monospace;
  font-size: 12px;
  line-height: 1.5;
  white-space: pre-wrap;
  word-break: break-all;
  max-height: 120px;
  overflow-y: auto;
  margin-top: 8px;
  background: #f8f8f8;
  padding: 8px;
  border-radius: 4px;
}

.judge-details {
  margin-top: 8px;
  background: var(--bg-card);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-card);
  padding: 8px 12px;
}

.test-point {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 4px 0;
  font-size: 13px;
}

.test-point + .test-point {
  border-top: 1px solid var(--color-border);
}

.tp-label {
  color: var(--color-text-regular);
  min-width: 90px;
}

.tp-meta {
  color: var(--color-text-secondary);
  font-size: 12px;
  margin-left: auto;
}

/* 题目描述 */
.problem-desc {
  font-size: 14px;
  line-height: 1.7;
  color: var(--color-text-regular);
}

.problem-desc :deep(h1),
.problem-desc :deep(h2),
.problem-desc :deep(h3) {
  margin: 16px 0 8px;
  color: var(--color-text-primary);
}

.problem-desc :deep(p) {
  margin: 8px 0;
}

.problem-desc :deep(pre) {
  background: #f5f5f5;
  border-radius: 6px;
  padding: 10px 14px;
  overflow-x: auto;
  font-size: 13px;
}

.problem-desc :deep(code) {
  font-family: 'Consolas', 'Monaco', monospace;
  font-size: 13px;
}

.problem-section {
  margin-top: 20px;
}

.problem-section h4 {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin-bottom: 8px;
}

.problem-section p {
  font-size: 14px;
  color: var(--color-text-regular);
  line-height: 1.6;
  white-space: pre-wrap;
}
</style>
