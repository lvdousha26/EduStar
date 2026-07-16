<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Refresh, Edit, Delete, List } from '@element-plus/icons-vue'
import request from '@/shared/utils/request'

const loading = ref(false)
const problems = ref([])
const keyword = ref('')
const filterDifficulty = ref('')
const filterTag = ref('')

// 弹窗状态
const dialogVisible = ref(false)
const dialogTitle = ref('新建题目')
const isEditing = ref(false)
const editId = ref(null)
const submitting = ref(false)
const formRef = ref(null)

// 测试用例弹窗
const tcVisible = ref(false)
const tcProblemId = ref(null)
const tcProblemTitle = ref('')
const testCases = ref([])
const tcLoading = ref(false)

// 提交记录弹窗
const subVisible = ref(false)
const subProblemId = ref(null)
const subProblemTitle = ref('')
const submissions = ref([])
const subLoading = ref(false)
const subPage = ref(1)
const subPageSize = ref(10)

const codeVisible = ref(false)
const codeContent = ref('')
const codeLanguage = ref('CPP')
const codeStudentName = ref('')

const form = reactive({
  title: '',
  description: '',
  inputDescription: '',
  outputDescription: '',
  hint: '',
  source: '',
  difficulty: 'MEDIUM',
  tags: '',
  timeLimitMs: 1000,
  memoryLimitKb: 262144,
  judgeMode: 'EXACT',
  spjSource: '',
  isPublic: 1,
  testCases: [{ inputData: '', expectedOutput: '', isSample: 1, sortOrder: 1 }],
})

const formRules = {
  title: [{ required: true, message: '请输入题目标题', trigger: 'blur' }],
  description: [{ required: true, message: '请输入题目描述', trigger: 'blur' }],
  difficulty: [{ required: true, message: '请选择难度', trigger: 'change' }],
  timeLimitMs: [{ required: true, message: '请输入时间限制', trigger: 'blur' }],
  memoryLimitKb: [{ required: true, message: '请输入内存限制', trigger: 'blur' }],
}

const difficultyOptions = [
  { label: '简单', value: 'EASY' },
  { label: '中等', value: 'MEDIUM' },
  { label: '困难', value: 'HARD' },
]

const judgeModeOptions = [
  { label: '精确比对', value: 'EXACT' },
  { label: 'Special Judge', value: 'SPJ' },
]

function difficultyTagType(d) {
  return d === 'EASY' ? 'success' : d === 'MEDIUM' ? 'warning' : 'danger'
}

function difficultyLabel(d) {
  return d === 'EASY' ? '简单' : d === 'MEDIUM' ? '中等' : '困难'
}

async function fetchProblems() {
  loading.value = true
  try {
    const res = await request.get('/admin/oj/problems')
    problems.value = res.data || []
  } catch {
    ElMessage.error('获取题目列表失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() { fetchProblems() }
function handleReset() {
  keyword.value = ''
  filterDifficulty.value = ''
  filterTag.value = ''
  fetchProblems()
}

function resetForm() {
  form.title = ''
  form.description = ''
  form.inputDescription = ''
  form.outputDescription = ''
  form.hint = ''
  form.source = ''
  form.difficulty = 'MEDIUM'
  form.tags = ''
  form.timeLimitMs = 1000
  form.memoryLimitKb = 262144
  form.judgeMode = 'EXACT'
  form.spjSource = ''
  form.isPublic = 1
  form.testCases = [{ inputData: '', expectedOutput: '', isSample: 1, sortOrder: 1 }]
  formRef.value?.resetFields()
}

function openCreateDialog() {
  isEditing.value = false
  editId.value = null
  dialogTitle.value = '新建题目'
  resetForm()
  dialogVisible.value = true
}

function openEditDialog(row) {
  isEditing.value = true
  editId.value = row.id
  dialogTitle.value = '编辑题目'
  Promise.all([
    request.get(`/admin/oj/problems/${row.id}`),
    request.get(`/admin/oj/problems/${row.id}/test-cases`),
  ]).then(([problemRes, tcRes]) => {
    const p = problemRes.data
    form.title = p.title
    form.description = p.description
    form.inputDescription = p.inputDescription || ''
    form.outputDescription = p.outputDescription || ''
    form.hint = p.hint || ''
    form.source = p.source || ''
    form.difficulty = p.difficulty
    form.tags = p.tags || ''
    form.timeLimitMs = p.timeLimitMs
    form.memoryLimitKb = p.memoryLimitKb
    form.judgeMode = p.judgeMode || 'EXACT'
    form.spjSource = p.spjSource || ''
    form.isPublic = p.isPublic
    const testCases = tcRes.data || []
    form.testCases = testCases.length > 0
      ? testCases.map(tc => ({
          inputData: tc.inputData || '',
          expectedOutput: tc.expectedOutput || '',
          isSample: tc.isSample,
          sortOrder: tc.sortOrder,
        }))
      : [{ inputData: '', expectedOutput: '', isSample: 1, sortOrder: 1 }]
    dialogVisible.value = true
  }).catch(() => ElMessage.error('获取题目详情失败'))
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  if (form.testCases.length === 0) {
    ElMessage.warning('请至少添加一个测试用例')
    return
  }
  submitting.value = true
  try {
    const payload = {
      title: form.title,
      description: form.description,
      inputDescription: form.inputDescription,
      outputDescription: form.outputDescription,
      hint: form.hint,
      source: form.source,
      difficulty: form.difficulty,
      tags: form.tags,
      timeLimitMs: form.timeLimitMs,
      memoryLimitKb: form.memoryLimitKb,
      judgeMode: form.judgeMode,
      spjSource: form.judgeMode === 'SPJ' ? form.spjSource : null,
      isPublic: form.isPublic,
      testCases: form.testCases.filter(tc => tc.inputData.trim() || tc.expectedOutput.trim()),
    }
    if (isEditing.value) {
      await request.put(`/admin/oj/problems/${editId.value}`, payload)
      ElMessage.success('更新成功')
    } else {
      await request.post('/admin/oj/problems', payload)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    fetchProblems()
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row) {
  await ElMessageBox.confirm(
    `确定删除题目「${row.title}」吗？`,
    '删除确认',
    { confirmButtonText: '确定删除', cancelButtonText: '取消', type: 'warning' },
  )
  await request.delete(`/admin/oj/problems/${row.id}`)
  ElMessage.success('已删除')
  fetchProblems()
}

function addTestCase() {
  form.testCases.push({ inputData: '', expectedOutput: '', isSample: 0, sortOrder: form.testCases.length + 1 })
}

function removeTestCase(index) {
  form.testCases.splice(index, 1)
}

async function openTestCases(row) {
  tcProblemId.value = row.id
  tcProblemTitle.value = row.title
  tcVisible.value = true
  tcLoading.value = true
  try {
    const res = await request.get(`/admin/oj/problems/${row.id}/test-cases`)
    testCases.value = res.data || []
  } finally {
    tcLoading.value = false
  }
}

async function openSubmissions(row) {
  subProblemId.value = row.id
  subProblemTitle.value = row.title
  subVisible.value = true
  subLoading.value = true
  subPage.value = 1
  try {
    const res = await request.get(`/admin/oj/problems/${row.id}/submissions`)
    submissions.value = res.data || []
  } finally {
    subLoading.value = false
  }
}

function paginatedSubmissions() {
  const start = (subPage.value - 1) * subPageSize.value
  return submissions.value.slice(start, start + subPageSize.value)
}

function viewCode(row) {
  codeContent.value = row.sourceCode
  codeLanguage.value = row.language
  codeStudentName.value = row.studentName
  codeVisible.value = true
}

function formatTime(time) {
  if (!time) return '-'
  return time.replace('T', ' ').substring(0, 16)
}

function statusLabel(s) {
  const map = { AC: '通过', WA: '答案错误', TLE: '超时', MLE: '内存超限', RE: '运行错误', CE: '编译错误',
    PENDING: '等待', COMPILING: '编译中', JUDGING: '判题中', SystemError: '系统错误' }
  return map[s] || s
}

function statusTagType(s) {
  return s === 'AC' ? 'success' : s === 'CE' ? 'info' : s === 'WA' || s === 'RE' || s === 'SystemError' ? 'danger' : 'warning'
}

function filteredProblems() {
  let list = problems.value
  if (filterDifficulty.value) list = list.filter(p => p.difficulty === filterDifficulty.value)
  if (filterTag.value.trim()) {
    const ft = filterTag.value.trim().toLowerCase()
    list = list.filter(p => (p.tags || '').toLowerCase().includes(ft))
  }
  if (keyword.value.trim()) {
    const kw = keyword.value.trim().toLowerCase()
    list = list.filter(p => p.title.toLowerCase().includes(kw) || String(p.id) === kw)
  }
  return list
}

onMounted(() => {
  fetchProblems()
})
</script>

<template>
  <div class="oj-admin">
    <div class="page-header">
      <h2>OJ管理</h2>
      <el-button type="primary" :icon="Plus" @click="openCreateDialog">新建题目</el-button>
    </div>

    <div class="filter-bar glass-card">
      <el-input
        v-model="keyword"
        placeholder="搜索题目"
        clearable
        :prefix-icon="Search"
        style="width: 200px"
        @keyup.enter="handleSearch"
      />
      <el-select v-model="filterDifficulty" placeholder="难度筛选" clearable style="width: 140px">
        <el-option v-for="o in difficultyOptions" :key="o.value" :label="o.label" :value="o.value" />
      </el-select>
      <el-input
        v-model="filterTag"
        placeholder="标签筛选"
        clearable
        style="width: 140px"
        @keyup.enter="handleSearch"
      />
      <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
      <el-button :icon="Refresh" @click="handleReset">重置</el-button>
    </div>

    <div class="glass-card table-card">
      <el-table :data="filteredProblems()" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="title" label="题目标题" min-width="160" show-overflow-tooltip />
        <el-table-column prop="difficulty" label="难度" width="80">
          <template #default="{ row }">
            <el-tag :type="difficultyTagType(row.difficulty)" size="small">
              {{ difficultyLabel(row.difficulty) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="通过率" width="120">
          <template #default="{ row }">
            {{ row.submitCount ? (row.acceptCount / row.submitCount * 100).toFixed(1) + '%' : '0%' }}
            <span style="font-size:12px;color:var(--color-text-secondary)">
              ({{ row.acceptCount }}/{{ row.submitCount }})
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="160">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="300" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :icon="List" @click="openTestCases(row)">用例</el-button>
            <el-button link type="primary" @click="openSubmissions(row)">提交</el-button>
            <el-button link type="primary" :icon="Edit" @click="openEditDialog(row)">编辑</el-button>
            <el-button link type="danger" :icon="Delete" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 新建/编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="780px"
      :close-on-click-modal="false"
      @closed="formRef?.resetFields()"
    >
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="100px">
        <el-row :gutter="16">
          <el-col :span="14">
            <el-form-item label="题目标题" prop="title">
              <el-input v-model="form.title" placeholder="如：A+B Problem" />
            </el-form-item>
          </el-col>
          <el-col :span="10">
            <el-form-item label="难度" prop="difficulty">
              <el-select v-model="form.difficulty" style="width: 100%">
                <el-option v-for="o in difficultyOptions" :key="o.value" :label="o.label" :value="o.value" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="题目描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="6"
            placeholder="Markdown 格式，支持代码块和公式"
          />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="输入格式">
              <el-input v-model="form.inputDescription" type="textarea" :rows="2" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="输出格式">
              <el-input v-model="form.outputDescription" type="textarea" :rows="2" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="时间限制(ms)" prop="timeLimitMs">
              <el-input-number v-model="form.timeLimitMs" :min="100" :max="10000" :step="100" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="内存限制(KB)" prop="memoryLimitKb">
              <el-input-number v-model="form.memoryLimitKb" :min="16384" :max="1048576" :step="16384" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="状态">
              <el-switch v-model="form.isPublic" :active-value="1" :inactive-value="0" active-text="公开" inactive-text="隐藏" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="标签">
              <el-input v-model="form.tags" placeholder="逗号分隔，如：数组,排序,递归" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="来源">
              <el-input v-model="form.source" placeholder="如：LeetCode 1" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="判题模式">
          <el-select v-model="form.judgeMode" style="width: 160px">
            <el-option v-for="o in judgeModeOptions" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.judgeMode === 'SPJ'" label="SPJ 代码">
          <el-input v-model="form.spjSource" type="textarea" :rows="4" placeholder="Special Judge 的 C/C++ 源代码" />
        </el-form-item>

        <!-- 测试用例 -->
        <el-divider content-position="left">测试用例</el-divider>
        <div v-for="(tc, index) in form.testCases" :key="index" class="test-case-row">
          <div class="tc-header">
            <span>测试点 #{{ index + 1 }}</span>
            <el-switch v-model="tc.isSample" :active-value="1" :inactive-value="0" active-text="样例" size="small" />
            <el-button type="danger" text size="small" @click="removeTestCase(index)" v-if="form.testCases.length > 1">删除</el-button>
          </div>
          <el-row :gutter="12">
            <el-col :span="12">
              <el-input v-model="tc.inputData" type="textarea" :rows="3" placeholder="输入数据" />
            </el-col>
            <el-col :span="12">
              <el-input v-model="tc.expectedOutput" type="textarea" :rows="3" placeholder="期望输出" />
            </el-col>
          </el-row>
        </div>
        <el-button type="primary" text :icon="Plus" @click="addTestCase" style="margin-top: 8px">添加测试点</el-button>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">保存</el-button>
      </template>
    </el-dialog>

    <!-- 测试用例查看弹窗 -->
    <el-dialog v-model="tcVisible" :title="`测试用例：${tcProblemTitle}`" width="700px">
      <el-table :data="testCases" v-loading="tcLoading" stripe max-height="400px">
        <el-table-column type="index" label="#" width="50" />
        <el-table-column prop="inputData" label="输入" min-width="200" show-overflow-tooltip />
        <el-table-column prop="expectedOutput" label="期望输出" min-width="200" show-overflow-tooltip />
        <el-table-column prop="isSample" label="样例" width="70">
          <template #default="{ row }">
            <el-tag v-if="row.isSample" type="success" size="small">是</el-tag>
            <span v-else style="color:var(--color-text-secondary)">否</span>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <!-- 提交记录弹窗 -->
    <el-dialog v-model="subVisible" :title="`提交记录：${subProblemTitle}`" width="900px" @closed="subPage = 1">
      <el-table :data="paginatedSubmissions()" v-loading="subLoading" stripe max-height="400px">
        <el-table-column prop="studentName" label="学生" width="100" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="timeUsedMs" label="耗时(ms)" width="90" />
        <el-table-column label="内存(KB)" width="90">
          <template #default="{ row }">{{ row.memoryUsedKb || '-' }}</template>
        </el-table-column>
        <el-table-column prop="submitTime" label="提交时间" width="160">
          <template #default="{ row }">{{ formatTime(row.submitTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="80" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="viewCode(row)">代码</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div style="margin-top: 12px; display: flex; justify-content: flex-end">
        <el-pagination
          v-model:current-page="subPage"
          :page-size="subPageSize"
          :total="submissions.length"
          layout="total, prev, pager, next"
          small
        />
      </div>
    </el-dialog>

    <!-- 代码查看弹窗 -->
    <el-dialog v-model="codeVisible" :title="`源代码：${codeStudentName}`" width="700px">
      <div style="max-height: 500px; overflow: auto; background: #1e1e1e; border-radius: 8px; padding: 16px">
        <pre style="margin: 0; color: #d4d4d4; font-family: 'Consolas','Monaco',monospace; font-size: 13px; line-height: 1.6; white-space: pre-wrap; word-break: break-all">{{ codeContent }}</pre>
      </div>
    </el-dialog>
  </div>
</template>

<style scoped>
.oj-admin {
  padding: 20px 24px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.page-header h2 {
  font-size: 20px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
}

.filter-bar {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 16px;
  margin-bottom: 16px;
  border-radius: var(--radius-card);
}

.table-card {
  padding: 16px;
  border-radius: var(--radius-card);
}

.test-case-row {
  background: var(--bg-page);
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 10px;
}

.tc-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
  font-size: 13px;
  font-weight: 500;
}
</style>
