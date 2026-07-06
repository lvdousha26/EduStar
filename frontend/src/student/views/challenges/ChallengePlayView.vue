<script setup>
import { ref, watch, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Back, Right, Select, CloseBold, Star, WarningFilled, Money } from '@element-plus/icons-vue'
import { useAiStore } from '@/stores/ai'
import request from '@/shared/utils/request'

const route = useRoute()
const router = useRouter()
const aiStore = useAiStore()

// 从路由参数读取当前关卡
function getLevelId() {
  return Number(route.params.levelId)
}

// ========== 状态 ==========
const questions = ref([])
const currentIndex = ref(0)
const errorCount = ref(0)
const userAnswer = ref('')
const feedback = ref(null)
const loading = ref(false)
const completed = ref(false)
const result = ref(null)
const errorMsg = ref('')
const reviewMode = ref(false)
const reviewData = ref(null)
// 答题记录: questionId → { userAnswer, correct }
const answerHistory = ref({})

// ========== 计算属性 ==========
const currentQuestion = computed(() => questions.value[currentIndex.value] || null)
const progress = computed(() =>
  questions.value.length > 0
    ? Math.round(((currentIndex.value) / questions.value.length) * 100)
    : 0
)
const isLastQuestion = computed(() => currentIndex.value >= questions.value.length - 1)

const optionKeys = ['A', 'B', 'C', 'D']

function getOptionText(q, key) {
  const map = { A: q.optionA, B: q.optionB, C: q.optionC, D: q.optionD }
  return map[key] || ''
}

// ========== 数据加载 ==========
async function fetchQuestions() {
  loading.value = true
  errorMsg.value = ''
  reviewMode.value = false
  try {
    const res = await request.get(`/challenges/levels/${getLevelId()}/questions`)
    questions.value = res.data
    if (questions.value.length === 0) {
      errorMsg.value = '该关卡没有习题'
    }
  } catch (err) {
    // request 拦截器把业务错误转成了 Error(message)，所以取 err.message
    const msg = err?.message || '获取习题失败'
    if (msg.includes('已通关')) {
      await fetchReview()
    } else if (msg.includes('未解锁')) {
      errorMsg.value = '该关卡尚未解锁，请先完成前置关卡'
    } else {
      errorMsg.value = msg
    }
  } finally {
    loading.value = false
  }
}

async function fetchReview() {
  try {
    const res = await request.get(`/challenges/levels/${getLevelId()}/review`)
    reviewData.value = res.data
    reviewMode.value = true
  } catch {
    errorMsg.value = '该关卡已经通关，不可重复挑战'
  }
}

function resetState() {
  currentIndex.value = 0
  errorCount.value = 0
  userAnswer.value = ''
  feedback.value = null
  completed.value = false
  result.value = null
  errorMsg.value = ''
  reviewMode.value = false
  reviewData.value = null
  answerHistory.value = {}
}

// 监听路由参数变化，切换关卡时重新加载
watch(() => route.params.levelId, (newId, oldId) => {
  if (newId !== oldId) {
    resetState()
    fetchQuestions()
  }
})

// 初始化
fetchQuestions()

// 监听全局 AI 面板打开，注入当前题目上下文
watch(() => aiStore.panelState, (state) => {
  if (state === 'open' && currentQuestion.value) {
    const q = currentQuestion.value
    let ctx = `【题目】${q.stem}`
    if (q.questionType === 'SINGLE_CHOICE') {
      const opts = optionKeys.filter(k => getOptionText(q, k)).map(k => `${k}. ${getOptionText(q, k)}`)
      ctx += `\n【选项】${opts.join('；')}`
    }
    ctx += '\n【类型】' + (q.questionType === 'SINGLE_CHOICE' ? '单选题' : '填空题')
    ctx += '\n【要求】请给我解题思路引导，不要直接给出答案。'
    aiStore.inputContext = 'explain'
    aiStore.selectedText = ctx
    aiStore.sendMessage('请帮我分析这道题')
  }
})

// ========== 答题 ==========
async function submitAnswer() {
  if (!userAnswer.value.trim()) {
    ElMessage.warning('请输入或选择答案')
    return
  }

  const qid = currentQuestion.value.id
  const ans = userAnswer.value.trim()

  loading.value = true
  try {
    const res = await request.post('/challenges/questions/submit', {
      questionId: qid,
      answer: ans,
    })
    feedback.value = res.data
    // 记录答题历史
    answerHistory.value[qid] = {
      userAnswer: ans,
      correct: res.data.correct,
      feedback: res.data.feedback,
      explanation: res.data.explanation,
    }
    if (!res.data.correct) {
      errorCount.value++
    }
  } catch {
    ElMessage.error('提交失败')
  } finally {
    loading.value = false
  }
}

function nextQuestion() {
  userAnswer.value = ''
  feedback.value = null

  if (isLastQuestion.value) {
    completeLevel()
  } else {
    currentIndex.value++
  }
}

async function completeLevel() {
  loading.value = true
  try {
    const res = await request.post(`/challenges/levels/${getLevelId()}/complete`, null, {
      params: { errorCount: errorCount.value },
    })
    result.value = res.data
    completed.value = true
  } catch (err) {
    ElMessage.error(err.response?.data?.message || '结算失败')
  } finally {
    loading.value = false
  }
}

// ========== 导航 ==========
function goBack() {
  router.push('/student/challenges')
}

function goNextLevel() {
  if (result.value?.nextLevelId) {
    router.push(`/student/challenges/${result.value.nextLevelId}`)
  }
}

function selectOption(opt) {
  if (feedback.value) return
  userAnswer.value = opt
  submitAnswer()
}
</script>

<template>
  <div class="page-container">
    <!-- ====== 错误态 ====== -->
    <div v-if="errorMsg" class="glass-card error-card">
      <el-icon :size="48" color="#909399"><WarningFilled /></el-icon>
      <h3>{{ errorMsg }}</h3>
      <el-button type="primary" @click="goBack" style="margin-top: 16px">
        <el-icon><Back /></el-icon> 返回关卡地图
      </el-button>
    </div>

    <!-- ====== 回顾模式（已通关） ====== -->
    <div v-else-if="reviewMode && reviewData" class="review-page">
      <div class="glass-card review-header-card">
        <div class="review-header-top">
          <h2>{{ reviewData.levelName }}</h2>
          <el-tag type="success" size="large">已通关</el-tag>
        </div>
        <div class="review-stats">
          <span>
            <el-icon :size="20" color="#f7ba2a"><Star /></el-icon>
            {{ reviewData.stars }}/3 星
          </span>
          <span>挑战 {{ reviewData.attemptCount }} 次</span>
          <span>通关时间：{{ reviewData.completionTime }}</span>
        </div>
      </div>

      <div class="review-questions">
        <div v-for="(q, idx) in reviewData.questions" :key="q.id" class="glass-card review-q-card">
          <div class="review-q-header">
            <span class="review-q-num">第 {{ idx + 1 }} 题</span>
            <el-tag :type="q.questionType === 'SINGLE_CHOICE' ? '' : 'warning'" size="small">
              {{ q.questionType === 'SINGLE_CHOICE' ? '单选' : '填空' }}
            </el-tag>
          </div>
          <p class="review-q-stem">{{ q.stem }}</p>

          <!-- 单选题选项（标出正确答案） -->
          <div v-if="q.questionType === 'SINGLE_CHOICE'" class="review-options">
            <div v-for="opt in optionKeys" :key="opt"
              v-show="getOptionText(q, opt)"
              class="review-opt"
              :class="{ 'is-answer': opt === q.correctAnswer }">
              <span class="opt-letter">{{ opt }}</span>
              <span>{{ getOptionText(q, opt) }}</span>
              <el-icon v-if="opt === q.correctAnswer" color="#6aad50" :size="18"><Select /></el-icon>
            </div>
          </div>
          <!-- 填空题正确答案 -->
          <div v-else class="review-fill-answer">
            <span class="answer-label">正确答案：</span>
            <el-tag type="success">{{ q.correctAnswer }}</el-tag>
          </div>

          <p v-if="q.explanation" class="review-q-explain">{{ q.explanation }}</p>
        </div>
      </div>

      <div style="text-align: center; margin-top: 20px;">
        <el-button @click="goBack">
          <el-icon><Back /></el-icon> 返回关卡地图
        </el-button>
      </div>
    </div>

    <!-- ====== 通关结算 ====== -->
    <div v-else-if="completed" class="glass-card result-card">
      <div class="result-header">
        <el-icon :size="48" color="#6aad50"><Select /></el-icon>
        <h2>关卡通关！</h2>
        <p>{{ result?.message }}</p>
      </div>
      <div class="result-stars">
        <el-icon v-for="s in 3" :key="s" :size="40"
          :color="s <= result?.stars ? '#f7ba2a' : '#e8e8e8'">
          <Star />
        </el-icon>
      </div>
      <div class="result-detail">
        <div class="result-item">
          <el-icon :size="22" color="#666"><Money /></el-icon>
          <span>+{{ result?.coinsEarned }} 金币</span>
        </div>
        <div class="result-item">
          <span>错误 {{ errorCount }} 次</span>
        </div>
      </div>

      <!-- 回顾题目 -->
      <div class="review-section glass-card" style="margin-top: 24px; padding: 20px; text-align: left;">
        <h4 style="margin-bottom: 16px;">📋 答题回顾</h4>
        <div v-for="(q, idx) in questions" :key="q.id" class="review-item"
          :class="{ correct: answerHistory[q.id]?.correct, wrong: answerHistory[q.id] && !answerHistory[q.id].correct }">
          <div class="review-header">
            <span class="review-num">第 {{ idx + 1 }} 题</span>
            <el-tag :type="answerHistory[q.id]?.correct ? 'success' : 'danger'" size="small">
              {{ answerHistory[q.id]?.correct ? '正确' : '错误' }}
            </el-tag>
          </div>
          <p class="review-stem">{{ q.stem }}</p>
          <div class="review-answer">
            <span>你的答案：<strong>{{ answerHistory[q.id]?.userAnswer || '未作答' }}</strong></span>
            <span v-if="!answerHistory[q.id]?.correct" style="margin-left: 12px;">
              正确答案：<strong style="color: #111;">{{ q.correctAnswer }}</strong>
            </span>
          </div>
          <p v-if="answerHistory[q.id]?.explanation" class="review-explanation">
            {{ answerHistory[q.id].explanation }}
          </p>
        </div>
      </div>

      <div style="margin-top: 24px; display: flex; gap: 12px; justify-content: center;">
        <el-button @click="goBack">
          <el-icon><Back /></el-icon> 返回关卡地图
        </el-button>
        <el-button v-if="result?.nextLevelUnlocked" type="primary" @click="goNextLevel">
          继续闯关 <el-icon><Right /></el-icon>
        </el-button>
      </div>
    </div>

    <!-- ====== 答题区 ====== -->
    <div v-else-if="currentQuestion" class="quiz-area">
      <!-- 进度条 -->
      <div class="glass-card progress-bar">
        <div class="progress-info">
          <span>关卡 {{ getLevelId() }}</span>
          <span>{{ currentIndex + 1 }} / {{ questions.length }}</span>
        </div>
        <el-progress :percentage="progress" :stroke-width="8" color="#6aad50" />
      </div>

      <!-- 题目 -->
      <div class="glass-card question-card" v-loading="loading">
        <el-tag :type="currentQuestion.questionType === 'SINGLE_CHOICE' ? '' : 'warning'" size="small" class="q-type-tag">
          {{ currentQuestion.questionType === 'SINGLE_CHOICE' ? '单选题' : '填空题' }}
        </el-tag>

        <h3 class="question-stem">{{ currentQuestion.stem }}</h3>

        <!-- 单选 -->
        <div v-if="currentQuestion.questionType === 'SINGLE_CHOICE'" class="options">
          <div
            v-for="opt in optionKeys"
            :key="opt"
            v-show="getOptionText(currentQuestion, opt)"
            class="option-item"
            :class="{
              selected: userAnswer === opt && !feedback,
              correct: feedback && opt === userAnswer && feedback.correct,
              wrong: feedback && opt === userAnswer && !feedback.correct,
            }"
            @click="selectOption(opt)"
          >
            <span class="option-letter">{{ opt }}</span>
            <span class="option-text">{{ getOptionText(currentQuestion, opt) }}</span>
            <el-icon v-if="feedback && opt === userAnswer && feedback.correct" color="#6aad50" :size="20"><Select /></el-icon>
            <el-icon v-if="feedback && opt === userAnswer && !feedback.correct" color="#d08080" :size="20"><CloseBold /></el-icon>
          </div>
        </div>

        <!-- 填空 -->
        <div v-else class="fill-blank">
          <el-input
            v-model="userAnswer"
            placeholder="请输入答案"
            :disabled="!!feedback"
            size="large"
            @keyup.enter="!feedback && submitAnswer()"
          />
          <el-button
            type="primary"
            :disabled="!!feedback"
            @click="submitAnswer"
            style="margin-top: 12px"
          >
            提交答案
          </el-button>
        </div>

        <!-- 反馈 -->
        <div v-if="feedback" class="feedback" :class="{ correct: feedback.correct, wrong: !feedback.correct }">
          <p class="feedback-msg">
            <el-icon v-if="feedback.correct" color="#6aad50"><Select /></el-icon>
            <el-icon v-else color="#d08080"><CloseBold /></el-icon>
            {{ feedback.feedback }}
          </p>
          <p v-if="feedback.explanation" class="feedback-explanation">
            {{ feedback.explanation }}
          </p>
        </div>

        <!-- 下一题 -->
        <div v-if="feedback" class="next-btn-area">
          <el-button type="primary" size="large" @click="nextQuestion">
            {{ isLastQuestion ? '完成闯关' : '下一题' }}
            <el-icon><Right /></el-icon>
          </el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.page-container {
  padding: 24px;
  max-width: 720px;
  margin: 0 auto;
}

/* 错误态 */
.error-card {
  padding: 60px 40px; text-align: center;
  display: flex; flex-direction: column; align-items: center; gap: 12px;
}
.error-card h3 { color: var(--color-text-secondary); font-weight: 500; }

/* 结算 */
.result-card { padding: 40px; text-align: center; }
.result-header { margin-bottom: 16px; }
.result-header h2 { font-size: 28px; margin: 8px 0; color: var(--color-text-primary); }
.result-stars { margin: 20px 0; display: flex; justify-content: center; gap: 8px; }
.result-detail { display: flex; justify-content: center; gap: 32px; margin: 20px 0; }
.result-item { font-size: 18px; display: flex; align-items: center; gap: 8px; }

/* 答题回顾 */
.review-item {
  padding: 14px; border-radius: 8px; margin-bottom: 10px;
  border-left: 4px solid #e0e0e0;
}
.review-item.correct { border-left-color: #b3d9a0; background: #f6fcf4; }
.review-item.wrong { border-left-color: #e8b0b0; background: #fdf6f6; }
.review-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 6px; }
.review-num { font-weight: 600; font-size: 13px; }
.review-stem { font-size: 14px; margin-bottom: 6px; color: var(--color-text-primary); }
.review-answer { font-size: 13px; color: var(--color-text-secondary); }
.review-explanation { font-size: 13px; color: var(--color-text-secondary); margin-top: 4px; }

/* 进度条 */
.progress-bar { padding: 16px 20px; margin-bottom: 20px; }
.progress-info { display: flex; justify-content: space-between; margin-bottom: 8px; font-size: 14px; color: var(--color-text-secondary); }

/* 题目卡片 */
.question-card { padding: 32px; }
.q-type-tag { margin-bottom: 16px; }
.question-stem { font-size: 18px; line-height: 1.6; margin-bottom: 24px; color: var(--color-text-primary); }

/* 选项 */
.options { display: flex; flex-direction: column; gap: 12px; }
.option-item {
  display: flex; align-items: center; gap: 12px;
  padding: 14px 16px; border: 2px solid #eee; border-radius: 10px;
  cursor: pointer; transition: all 0.2s;
}
.option-item:hover { border-color: #ccc; background: #fafafa; }
.option-item.selected { border-color: #999; background: #f5f5f5; }
.option-item.correct { border-color: #b3d9a0; background: #f6fcf4; }
.option-item.wrong { border-color: #e8b0b0; background: #fdf6f6; }
.option-item.correct .option-letter { background: #e8f5e0; color: #7ab860; }
.option-item.wrong .option-letter { background: #fae6e6; color: #d08080; }
.option-letter {
  width: 30px; height: 30px; border-radius: 50%;
  background: #f5f5f5; display: flex; align-items: center; justify-content: center;
  font-weight: 700; font-size: 14px; flex-shrink: 0;
}
.option-text { flex: 1; }

/* 填空 */
.fill-blank { margin-top: 8px; }

/* 反馈 */
.feedback { margin-top: 20px; padding: 16px; border-radius: 0.5rem; }
.feedback.correct { background: #f6fcf4; border: 1px solid #c8e6c0; }
.feedback.wrong { background: #fdf6f6; border: 1px solid #ecc8c8; }
.feedback-msg { font-weight: 600; font-size: 15px; margin-bottom: 8px; display: flex; align-items: center; gap: 6px; }
.feedback.correct .feedback-msg { color: #6aad50; }
.feedback.wrong .feedback-msg { color: #d08080; }
.feedback.correct .feedback-msg .el-icon { color: #6aad50; }
.feedback.wrong .feedback-msg .el-icon { color: #d08080; }
.feedback-explanation { font-size: 14px; color: var(--color-text-secondary); }
.next-btn-area { margin-top: 24px; text-align: center; }

/* 回顾模式 */
.review-page { max-width: 720px; margin: 0 auto; }
.review-header-card { padding: 24px 32px; margin-bottom: 20px; }
.review-header-top { display: flex; align-items: center; gap: 12px; margin-bottom: 12px; }
.review-header-top h2 { font-size: 20px; }
.review-stats { display: flex; gap: 24px; font-size: 14px; color: var(--color-text-secondary); align-items: center; }
.review-questions { display: flex; flex-direction: column; gap: 16px; }
.review-q-card { padding: 20px 24px; }
.review-q-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
.review-q-num { font-weight: 600; font-size: 14px; }
.review-q-stem { font-size: 15px; line-height: 1.6; margin-bottom: 14px; color: var(--color-text-primary); }
.review-options { display: flex; flex-direction: column; gap: 8px; }
.review-opt {
  display: flex; align-items: center; gap: 10px;
  padding: 10px 14px; border: 2px solid #eee; border-radius: 8px;
  font-size: 14px;
}
.review-opt.is-answer { border-color: #111; background: #f5f5f5; }
.opt-letter {
  width: 26px; height: 26px; border-radius: 50%;
  background: #f5f5f5; display: flex; align-items: center; justify-content: center;
  font-weight: 700; font-size: 13px; flex-shrink: 0;
}
.review-fill-answer { display: flex; align-items: center; gap: 8px; }
.answer-label { font-size: 14px; color: var(--color-text-secondary); }
.review-q-explain { font-size: 13px; color: var(--color-text-secondary); margin-top: 10px; padding-top: 10px; border-top: 1px solid #f0f0f0; }
</style>
