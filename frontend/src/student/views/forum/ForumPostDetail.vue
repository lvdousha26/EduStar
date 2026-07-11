<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, ChatDotSquare, View, Star } from '@element-plus/icons-vue'
import { marked } from 'marked'
import hljs from 'highlight.js'
import DOMPurify from 'dompurify'
import 'highlight.js/styles/github.css'
import request from '@/shared/utils/request'

const route = useRoute()
const router = useRouter()

marked.setOptions({
  highlight: (code, lang) => {
    if (lang && hljs.getLanguage(lang)) {
      return hljs.highlight(code, { language: lang }).value
    }
    return hljs.highlightAuto(code).value
  },
  breaks: true,
})

function renderMarkdown(text) {
  if (!text) return ''
  return DOMPurify.sanitize(marked(text))
}

const categoryLabelMap = {
  study: '学习交流',
  share: '经验分享',
  question: '问题求助',
  general: '其他',
}

const categoryClassMap = {
  study: 'cat-study',
  share: 'cat-share',
  question: 'cat-question',
  general: 'cat-general',
}

const post = ref(null)
const loading = ref(false)
const visible = ref(false)

const commentForm = reactive({
  content: '',
  parentId: null,
  replyToUserId: null,
})

const replyTarget = ref(null)
const submittingComment = ref(false)
const isFavorited = ref(false)
const favToggling = ref(false)

function startReply(comment) {
  commentForm.parentId = comment ? comment.id : null
  commentForm.replyToUserId = comment ? comment.authorId : null
  commentForm.content = ''
  replyTarget.value = comment || null
  nextTick(() => {
    const el = document.getElementById('reply-input')
    if (el) el.focus()
  })
}

function cancelReply() {
  commentForm.parentId = null
  commentForm.replyToUserId = null
  commentForm.content = ''
  replyTarget.value = null
}

async function fetchPost() {
  loading.value = true
  try {
    const id = route.params.id
    const res = await request.get(`/forum/posts/${id}`)
    post.value = res.data
    request.post(`/forum/posts/${id}/view`, null, { silent: true })
    // 记录浏览历史
    request.post('/user-center/history/record', {
      targetType: 'forum_post',
      targetId: Number(id),
    }, { silent: true }).catch(() => {})
    // 查询收藏状态
    request.get('/user-center/favorites/check', {
      params: { targetType: 'forum_post', targetId: id },
    }).then(res => { isFavorited.value = res.data?.favorited || false }).catch(() => {})
  } finally {
    loading.value = false
  }
}

async function handleLike() {
  try {
    const res = await request.post('/forum/like', {
      targetType: 'post',
      targetId: post.value.id,
    })
    post.value.liked = res.data
    post.value.likeCount += res.data ? 1 : -1
  } catch { /* 静默 */ }
}

async function toggleFavorite() {
  if (favToggling.value) return
  favToggling.value = true
  try {
    const res = await request.post('/user-center/favorites/toggle', {
      targetType: 'forum_post',
      targetId: Number(route.params.id),
    })
    isFavorited.value = res.data?.favorited || false
  } catch { /* 静默 */ }
  finally { favToggling.value = false }
}

async function handleCommentLike(comment) {
  try {
    const res = await request.post('/forum/like', {
      targetType: 'comment',
      targetId: comment.id,
    })
    comment.liked = res.data
    comment.likeCount += res.data ? 1 : -1
  } catch { /* 静默 */ }
}

async function handleSubmitComment() {
  if (!commentForm.content.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }
  submittingComment.value = true
  try {
    await request.post(`/forum/posts/${post.value.id}/comments`, {
      content: commentForm.content,
      parentId: commentForm.parentId || undefined,
      replyToUserId: commentForm.replyToUserId || undefined,
    })
    ElMessage.success('评论发表成功')
    cancelReply()
    fetchPost()
  } finally {
    submittingComment.value = false
  }
}

async function handleDeleteComment(comment) {
  try {
    await ElMessageBox.confirm('确定要删除该评论吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await request.delete(`/forum/comments/${comment.id}`)
    ElMessage.success('评论已删除')
    fetchPost()
  } catch { /* 取消 */ }
}

function goBack() {
  router.push('/student/forum')
}

function formatTime(time) {
  if (!time) return ''
  return time.replace('T', ' ').substring(0, 16)
}

onMounted(() => {
  requestAnimationFrame(() => { visible.value = true })
  fetchPost()
})
</script>

<template>
  <div :class="['detail-page', { visible }]">
    <div class="back-link" @click="goBack">
      <el-icon :size="16"><ArrowLeft /></el-icon>
      返回论坛列表
    </div>

    <div v-loading="loading">
      <template v-if="post">
        <!-- 帖子正文卡片 -->
        <div class="glass-card post-card">
          <div class="post-head">
            <div class="head-top">
              <span v-if="post.isPinned" class="pin-badge">置顶</span>
              <span v-if="post.category" :class="['cat-badge', categoryClassMap[post.category] || 'cat-general']">
                {{ categoryLabelMap[post.category] || post.category }}
              </span>
            </div>
            <h1 class="post-title">{{ post.title }}</h1>
            <div class="post-meta">
              <div class="meta-left">
                <el-avatar :src="post.authorAvatarUrl" :size="32" />
                <div class="meta-text">
                  <span class="author-name">{{ post.authorName }}</span>
                  <span class="meta-sub">
                    {{ formatTime(post.createTime) }}
                    · {{ post.viewCount }} 次浏览
                    · {{ post.commentCount }} 条评论
                  </span>
                </div>
              </div>
            </div>
          </div>

          <div class="post-body markdown-body" v-html="renderMarkdown(post.content)" />

          <div class="post-actions">
            <span
              :class="['like-btn', { liked: post.liked }]"
              @click="handleLike"
            >
              <span class="like-icon">{{ post.liked ? '❤️' : '🤍' }}</span>
              点赞 {{ post.likeCount || 0 }}
            </span>
            <span class="action-btn" @click="startReply(null)">
              <el-icon :size="15"><ChatDotSquare /></el-icon>
              回复
            </span>
            <span
              :class="['action-btn', 'fav-action', { favorited: isFavorited }]"
              @click="toggleFavorite"
            >
              <el-icon :size="15"><Star /></el-icon>
              {{ isFavorited ? '已收藏' : '收藏' }}
            </span>
          </div>
        </div>

        <!-- 评论区 -->
        <div class="comment-section glass-card">
          <h3 class="section-title">评论 ({{ post.commentCount || 0 }})</h3>

          <div v-if="post.comments && post.comments.length > 0" class="comment-list">
            <div
              v-for="comment in post.comments"
              :key="comment.id"
              class="comment-wrap"
              :style="{ paddingLeft: (comment.depth || 0) * 20 + 'px' }"
            >
              <div class="comment-item" :class="{ deleted: comment.isDeleted }">
                <div class="comment-head">
                  <div class="comment-author">
                    <el-avatar :src="comment.authorAvatarUrl" :size="24" />
                    <span class="author-name">{{ comment.authorName }}</span>
                    <span v-if="comment.replyToUserName" class="reply-hint">
                      <el-icon :size="12"><ArrowLeft /></el-icon>
                      {{ comment.replyToUserName }}
                    </span>
                  </div>
                  <span class="comment-time">{{ formatTime(comment.createTime) }}</span>
                </div>

                <div class="comment-body">
                  <template v-if="comment.isDeleted">
                    <span class="deleted-text">{{ comment.content }}</span>
                  </template>
                  <template v-else>
                    <div class="comment-md markdown-body" v-html="renderMarkdown(comment.content)" />
                  </template>
                </div>

                <div v-if="!comment.isDeleted" class="comment-foot">
                  <span class="foot-btn" @click="handleCommentLike(comment)">
                    {{ comment.liked ? '❤️' : '🤍' }} {{ comment.likeCount || 0 }}
                  </span>
                  <span class="foot-btn" @click="startReply(comment)">回复</span>
                  <span class="foot-btn danger" @click="handleDeleteComment(comment)">删除</span>
                </div>
              </div>
            </div>
          </div>

          <div v-else class="empty-comments">
            <el-empty description="暂无评论，来发表第一条评论吧" :image-size="60" />
          </div>

          <!-- 评论输入 -->
          <div class="reply-box">
            <div v-if="replyTarget" class="reply-target">
              回复 <strong>{{ replyTarget.authorName }}</strong>
              <span class="cancel-reply" @click="cancelReply">取消</span>
            </div>
            <el-input
              id="reply-input"
              v-model="commentForm.content"
              type="textarea"
              :rows="3"
              placeholder="写下你的评论...（支持 Markdown 语法）"
            />
            <div class="reply-submit">
              <el-button type="primary" :loading="submittingComment" @click="handleSubmitComment">
                发表评论
              </el-button>
            </div>
          </div>
        </div>
      </template>
    </div>
  </div>
</template>

<style scoped>
.detail-page {
  padding: 24px 28px;
  max-width: 860px;
  margin: 0 auto;
  opacity: 0;
  transform: translateY(12px);
  transition: opacity 0.5s ease, transform 0.5s ease;
}
.detail-page.visible {
  opacity: 1;
  transform: translateY(0);
}

.back-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  color: var(--color-text-secondary);
  cursor: pointer;
  margin-bottom: 20px;
  transition: color var(--transition-fast);
}

.back-link:hover {
  color: var(--color-text-primary);
}

/* 帖子卡片 */
.post-card {
  padding: 28px 32px;
  margin-bottom: 16px;
  border-radius: var(--radius-card);
}

.head-top {
  display: flex;
  gap: 6px;
  margin-bottom: 10px;
}

.pin-badge {
  padding: 1px 10px;
  font-size: 11px;
  font-weight: 600;
  color: #fff;
  background: var(--color-danger);
  border-radius: 4px;
}

.cat-badge {
  padding: 2px 10px;
  font-size: 11px;
  font-weight: 500;
  border-radius: 4px;
}

.cat-study { background: #e8f4fd; color: #409eff; }
.cat-share { background: #eafaee; color: #67c23a; }
.cat-question { background: #fef0e6; color: #e6a23c; }
.cat-general { background: #f0f0f0; color: #909399; }

.post-title {
  font-size: 22px;
  font-weight: 700;
  color: var(--color-text-primary);
  margin: 0 0 16px 0;
  line-height: 1.4;
}

.post-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.meta-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.meta-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.author-name {
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-primary);
}

.meta-sub {
  font-size: 12px;
  color: var(--color-text-placeholder);
}

.post-body {
  padding: 20px 0;
  border-top: 1px solid var(--color-border);
  border-bottom: 1px solid var(--color-border);
  margin: 20px 0;
}

.post-actions {
  display: flex;
  gap: 12px;
}

.like-btn,
.action-btn {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 6px 14px;
  font-size: 13px;
  color: var(--color-text-secondary);
  border-radius: 8px;
  cursor: pointer;
  transition: all var(--transition-fast);
  user-select: none;
}

.like-btn:hover,
.action-btn:hover {
  background: var(--bg-page);
}

.like-btn.liked {
  color: var(--color-danger);
}

.fav-action.favorited {
  color: #e6a23c;
}

.like-icon {
  font-size: 15px;
}

/* 评论区 */
.comment-section {
  padding: 24px 28px;
  border-radius: var(--radius-card);
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0 0 20px 0;
  padding-bottom: 14px;
  border-bottom: 1px solid var(--color-border);
}

.comment-list {
  display: flex;
  flex-direction: column;
  gap: 2px;
  margin-bottom: 24px;
}

.comment-wrap {
  border-left: 2px solid transparent;
  transition: border-color var(--transition-fast);
}

.comment-wrap:hover {
  border-left-color: var(--color-border);
}

.comment-item {
  padding: 12px 14px;
  border-radius: 8px;
  transition: background var(--transition-fast);
}

.comment-item:hover {
  background: var(--bg-page);
}

.comment-item.deleted {
  opacity: 0.45;
}

.comment-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.comment-author {
  display: flex;
  align-items: center;
  gap: 8px;
}

.comment-author .author-name {
  font-size: 13px;
  font-weight: 500;
}

.reply-hint {
  display: flex;
  align-items: center;
  gap: 3px;
  font-size: 12px;
  color: var(--color-text-placeholder);
}

.comment-time {
  font-size: 12px;
  color: var(--color-text-placeholder);
}

.comment-body {
  font-size: 14px;
  line-height: 1.65;
  color: var(--color-text-regular);
}

.comment-md {
  font-size: 14px;
}

.deleted-text {
  color: var(--color-text-placeholder);
  font-style: italic;
}

.comment-foot {
  display: flex;
  gap: 12px;
  margin-top: 8px;
}

.foot-btn {
  font-size: 12px;
  color: var(--color-text-placeholder);
  cursor: pointer;
  transition: color var(--transition-fast);
  user-select: none;
}

.foot-btn:hover {
  color: var(--color-text-secondary);
}

.foot-btn.danger:hover {
  color: var(--color-danger);
}

.empty-comments {
  padding: 32px 0;
}

/* 回复框 */
.reply-box {
  border-top: 1px solid var(--color-border);
  padding-top: 16px;
}

.reply-target {
  font-size: 13px;
  color: var(--color-text-secondary);
  margin-bottom: 10px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.cancel-reply {
  font-size: 12px;
  color: var(--color-text-placeholder);
  cursor: pointer;
}

.cancel-reply:hover {
  color: var(--color-danger);
}

.reply-submit {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

/* Markdown */
.markdown-body {
  font-size: 15px;
  line-height: 1.75;
  color: var(--color-text-regular);
}

.markdown-body :deep(h1),
.markdown-body :deep(h2),
.markdown-body :deep(h3) {
  margin-top: 20px;
  margin-bottom: 10px;
  font-weight: 600;
}

.markdown-body :deep(p) {
  margin-bottom: 10px;
}

.markdown-body :deep(pre) {
  background: #f6f8fa;
  border-radius: 8px;
  padding: 14px 18px;
  overflow-x: auto;
}

.markdown-body :deep(code) {
  font-family: 'Consolas', 'Monaco', 'Courier New', monospace;
  font-size: 13px;
}

.markdown-body :deep(blockquote) {
  border-left: 3px solid var(--color-border);
  padding: 4px 14px;
  color: var(--color-text-secondary);
  margin: 10px 0;
}

.markdown-body :deep(img) {
  max-width: 100%;
  border-radius: 6px;
}

.comment-md.markdown-body {
  font-size: 14px;
  line-height: 1.6;
}

.post-card:hover,
.comment-section:hover { transform: none !important; box-shadow: var(--shadow-card) !important; background: var(--bg-card) !important; }
</style>
