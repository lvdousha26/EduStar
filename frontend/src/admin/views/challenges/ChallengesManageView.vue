<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/shared/utils/request'

// ==================== 状态 ====================
const courses = ref([{ id: 1, name: '数据结构' }])
const selectedCourse = ref(1)
const chapters = ref([])
const activeChapter = ref(null)
const levels = ref([])
const activeLevel = ref(null)
const questions = ref([])

// 弹窗
const chapterDialog = ref(false)
const levelDialog = ref(false)
const questionDialog = ref(false)
const isEditing = ref(false)
const editId = ref(null)

const chapterFormRef = ref(null)
const levelFormRef = ref(null)
const questionFormRef = ref(null)

const chapterForm = reactive({ chapterName: '', sortOrder: 0 })
const levelForm = reactive({ levelName: '', sortOrder: 0, prerequisiteLevelId: null, requiredStars: 1, coinReward: 100 })
const questionForm = reactive({
  questionType: 'SINGLE_CHOICE', stem: '',
  optionA: '', optionB: '', optionC: '', optionD: '',
  correctAnswer: '', explanation: '', sortOrder: 0,
})

// ==================== 加载数据 ====================
async function loadChapters() {
  try {
    const res = await request.get('/admin/chapters', { params: { courseId: selectedCourse.value } })
    chapters.value = res.data
  } catch { ElMessage.error('加载章节失败') }
}

async function selectChapter(chapter) {
  activeChapter.value = chapter
  activeLevel.value = null
  questions.value = []
  try {
    const res = await request.get('/admin/levels', { params: { chapterId: chapter.id } })
    levels.value = res.data
  } catch { ElMessage.error('加载关卡失败') }
}

async function selectLevel(level) {
  activeLevel.value = level
  try {
    const res = await request.get('/admin/questions', { params: { levelId: level.id } })
    questions.value = res.data
  } catch { ElMessage.error('加载习题失败') }
}

// ==================== 章节 CRUD ====================
function openChapterDialog(editing, chapter) {
  if (editing) {
    isEditing.value = true
    editId.value = chapter.id
    chapterForm.chapterName = chapter.chapterName
    chapterForm.sortOrder = chapter.sortOrder
  } else {
    isEditing.value = false
    editId.value = null
    chapterForm.chapterName = ''
    chapterForm.sortOrder = 0
  }
  chapterDialog.value = true
}

async function saveChapter() {
  try {
    if (isEditing.value) {
      await request.put(`/admin/chapters/${editId.value}`, chapterForm)
      ElMessage.success('章节已更新')
    } else {
      await request.post('/admin/chapters', { ...chapterForm, courseId: selectedCourse.value })
      ElMessage.success('章节已创建')
    }
    chapterDialog.value = false
    loadChapters()
  } catch { ElMessage.error('操作失败') }
}

async function deleteChapter(id) {
  await ElMessageBox.confirm('确定删除该章节？所有关卡和习题将被删除。', '警告', { type: 'warning' })
  try {
    await request.delete(`/admin/chapters/${id}`)
    ElMessage.success('章节已删除')
    activeChapter.value = null
    levels.value = []
    loadChapters()
  } catch { /* cancel */ }
}

// ==================== 关卡 CRUD ====================
function openLevelDialog(editing, level) {
  if (editing && level) {
    isEditing.value = true
    editId.value = level.id
    levelForm.levelName = level.levelName
    levelForm.sortOrder = level.sortOrder
    levelForm.prerequisiteLevelId = level.prerequisiteLevelId
    levelForm.requiredStars = level.requiredStars
    levelForm.coinReward = level.coinReward
  } else {
    isEditing.value = false
    editId.value = null
    levelForm.levelName = ''
    levelForm.sortOrder = 0
    levelForm.prerequisiteLevelId = null
    levelForm.requiredStars = 1
    levelForm.coinReward = 100
  }
  levelDialog.value = true
}

async function saveLevel() {
  try {
    if (isEditing.value) {
      await request.put(`/admin/levels/${editId.value}`, levelForm)
      ElMessage.success('关卡已更新')
    } else {
      await request.post('/admin/levels', { ...levelForm, chapterId: activeChapter.value.id })
      ElMessage.success('关卡已创建')
    }
    levelDialog.value = false
    if (activeChapter.value) selectChapter(activeChapter.value)
  } catch { ElMessage.error('操作失败') }
}

async function deleteLevel(id) {
  await ElMessageBox.confirm('确定删除该关卡？所有习题将被删除。', '警告', { type: 'warning' })
  try {
    await request.delete(`/admin/levels/${id}`)
    ElMessage.success('关卡已删除')
    activeLevel.value = null
    questions.value = []
    if (activeChapter.value) selectChapter(activeChapter.value)
  } catch { /* cancel */ }
}

// ==================== 习题 CRUD ====================
function openQuestionDialog(editing, question) {
  if (editing && question) {
    isEditing.value = true
    editId.value = question.id
    questionForm.questionType = question.questionType
    questionForm.stem = question.stem
    questionForm.optionA = question.optionA || ''
    questionForm.optionB = question.optionB || ''
    questionForm.optionC = question.optionC || ''
    questionForm.optionD = question.optionD || ''
    questionForm.correctAnswer = question.correctAnswer
    questionForm.explanation = question.explanation || ''
    questionForm.sortOrder = question.sortOrder || 0
  } else {
    isEditing.value = false
    editId.value = null
    questionForm.questionType = 'SINGLE_CHOICE'
    questionForm.stem = ''
    questionForm.optionA = ''
    questionForm.optionB = ''
    questionForm.optionC = ''
    questionForm.optionD = ''
    questionForm.correctAnswer = ''
    questionForm.explanation = ''
    questionForm.sortOrder = 0
  }
  questionDialog.value = true
}

async function saveQuestion() {
  try {
    if (isEditing.value) {
      await request.put(`/admin/questions/${editId.value}`, questionForm)
      ElMessage.success('习题已更新')
    } else {
      await request.post('/admin/questions', { ...questionForm, levelId: activeLevel.value.id })
      ElMessage.success('习题已创建')
    }
    questionDialog.value = false
    if (activeLevel.value) selectLevel(activeLevel.value)
  } catch { ElMessage.error('操作失败') }
}

async function deleteQuestion(id) {
  await ElMessageBox.confirm('确定删除该习题？', '提示', { type: 'warning' })
  try {
    await request.delete(`/admin/questions/${id}`)
    ElMessage.success('习题已删除')
    if (activeLevel.value) selectLevel(activeLevel.value)
  } catch { /* cancel */ }
}

onMounted(loadChapters)
</script>

<template>
  <div class="manage-page" style="display: flex; gap: 20px; padding: 20px; height: calc(100vh - 60px);">
    <!-- 左侧：章节树 -->
    <div class="glass-card left-panel" style="width: 280px; flex-shrink: 0; padding: 16px; overflow-y: auto;">
      <div style="margin-bottom: 12px;">
        <el-select v-model="selectedCourse" @change="loadChapters" style="width: 100%;">
          <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
      </div>
      <el-button type="primary" size="small" style="width: 100%; margin-bottom: 12px;" @click="openChapterDialog(false)">
        + 新增章节
      </el-button>

      <div v-for="ch in chapters" :key="ch.id" style="margin-bottom: 4px;">
        <div
          class="tree-item chapter-item"
          :class="{ active: activeChapter?.id === ch.id }"
          @click="selectChapter(ch)"
        >
          <span>📁 {{ ch.chapterName }}</span>
          <span class="tree-actions">
            <el-button link size="small" @click.stop="openChapterDialog(true, ch)">✏️</el-button>
            <el-button link size="small" @click.stop="deleteChapter(ch.id)">🗑️</el-button>
          </span>
        </div>
        <!-- 关卡子节点 -->
        <div v-if="activeChapter?.id === ch.id" style="padding-left: 12px;">
          <div
            v-for="lv in levels"
            :key="lv.id"
            class="tree-item level-item"
            :class="{ active: activeLevel?.id === lv.id }"
            @click="selectLevel(lv)"
          >
            <span>🎯 {{ lv.levelName }}</span>
            <span class="tree-actions">
              <el-button link size="small" @click.stop="openLevelDialog(true, lv)">✏️</el-button>
              <el-button link size="small" @click.stop="deleteLevel(lv.id)">🗑️</el-button>
            </span>
          </div>
          <el-button v-if="activeChapter?.id === ch.id" size="small" style="width: 100%; margin-top: 4px;"
            @click="openLevelDialog(false)">
            + 新增关卡
          </el-button>
        </div>
      </div>
    </div>

    <!-- 右侧：关卡编辑 / 习题列表 -->
    <div class="glass-card right-panel" style="flex: 1; padding: 20px; overflow-y: auto;">
      <template v-if="activeLevel">
        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px;">
          <h3>🎯 {{ activeLevel.levelName }} — 习题列表</h3>
          <el-button type="primary" @click="openQuestionDialog(false)">+ 新增习题</el-button>
        </div>

        <!-- 关卡信息 -->
        <div class="level-info" style="margin-bottom: 16px; font-size: 13px; color: var(--color-text-secondary);">
          <span>金币奖励: {{ activeLevel.coinReward }}</span>
          <span style="margin-left: 16px;">所需星级: {{ activeLevel.requiredStars }}</span>
        </div>

        <el-table :data="questions" stripe style="width: 100%;" empty-text="暂无习题">
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column prop="questionType" label="题型" width="90">
            <template #default="{ row }">
              <el-tag :type="row.questionType === 'SINGLE_CHOICE' ? 'primary' : 'warning'" size="small">
                {{ row.questionType === 'SINGLE_CHOICE' ? '单选' : '填空' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="stem" label="题干" show-overflow-tooltip />
          <el-table-column prop="correctAnswer" label="正确答案" width="120" />
          <el-table-column label="操作" width="140">
            <template #default="{ row }">
              <el-button link @click="openQuestionDialog(true, row)">编辑</el-button>
              <el-button link @click="deleteQuestion(row.id)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </template>
      <template v-else>
        <div style="text-align: center; padding: 80px 0; color: var(--color-text-secondary);">
          <p style="font-size: 16px; color: var(--color-text-secondary);">请选择左侧章节和关卡</p>
        </div>
      </template>
    </div>

    <!-- 章节弹窗 -->
    <el-dialog v-model="chapterDialog" :title="isEditing ? '编辑章节' : '新增章节'" width="480px">
      <el-form ref="chapterFormRef" :model="chapterForm" label-width="80px">
        <el-form-item label="章节名称"><el-input v-model="chapterForm.chapterName" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="chapterForm.sortOrder" :min="0" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="chapterDialog = false">取消</el-button><el-button type="primary" @click="saveChapter">保存</el-button></template>
    </el-dialog>

    <!-- 关卡弹窗 -->
    <el-dialog v-model="levelDialog" :title="isEditing ? '编辑关卡' : '新增关卡'" width="500px">
      <el-form ref="levelFormRef" :model="levelForm" label-width="100px">
        <el-form-item label="关卡名称"><el-input v-model="levelForm.levelName" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="levelForm.sortOrder" :min="0" /></el-form-item>
        <el-form-item label="金币奖励"><el-input-number v-model="levelForm.coinReward" :min="0" /></el-form-item>
        <el-form-item label="所需星级"><el-input-number v-model="levelForm.requiredStars" :min="1" :max="3" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="levelDialog = false">取消</el-button><el-button type="primary" @click="saveLevel">保存</el-button></template>
    </el-dialog>

    <!-- 习题弹窗 -->
    <el-dialog v-model="questionDialog" :title="isEditing ? '编辑习题' : '新增习题'" width="640px">
      <el-form ref="questionFormRef" :model="questionForm" label-width="80px">
        <el-form-item label="题型">
          <el-radio-group v-model="questionForm.questionType">
            <el-radio value="SINGLE_CHOICE">单选题</el-radio>
            <el-radio value="FILL_BLANK">填空题</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="题干">
          <el-input v-model="questionForm.stem" type="textarea" :rows="3" />
        </el-form-item>
        <template v-if="questionForm.questionType === 'SINGLE_CHOICE'">
          <el-form-item label="选项A"><el-input v-model="questionForm.optionA" /></el-form-item>
          <el-form-item label="选项B"><el-input v-model="questionForm.optionB" /></el-form-item>
          <el-form-item label="选项C"><el-input v-model="questionForm.optionC" /></el-form-item>
          <el-form-item label="选项D"><el-input v-model="questionForm.optionD" /></el-form-item>
        </template>
        <el-form-item label="正确答案">
          <el-input v-model="questionForm.correctAnswer" :placeholder="questionForm.questionType === 'SINGLE_CHOICE' ? '如: A' : '如: 栈'" />
        </el-form-item>
        <el-form-item label="解析">
          <el-input v-model="questionForm.explanation" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="排序"><el-input-number v-model="questionForm.sortOrder" :min="0" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="questionDialog = false">取消</el-button><el-button type="primary" @click="saveQuestion">保存</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>
.tree-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 10px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.2s;
  font-size: 14px;
}

.tree-item:hover { background: #f0f2f5; }
.tree-item.active { background: #ecf5ff; color: var(--color-primary); font-weight: 600; }

.tree-actions { display: none; }
.tree-item:hover .tree-actions { display: inline-flex; gap: 2px; }

.level-item { padding-left: 8px; font-size: 13px; }
</style>
