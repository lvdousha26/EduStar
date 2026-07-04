<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, ChatDotSquare } from '@element-plus/icons-vue'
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

const post = ref(null)
const loading = ref(false)

const commentForm = reactive({
  content: '',
  parentId: null,
  replyToUserId: null,
})

const replyTarget = ref(null)
const submittingComment = ref(false)

function startReply(comment) {
  commentForm.parentId = comment.id
  commentForm.replyToUserId = comment.authorId
  commentForm.content = ''
  replyTarget.value = comment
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
    request.post(`/forum/posts/${id}/view`)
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
  } catch {
    // ignore
  }
}

async function handleCommentLike(comment) {
  try {
    const res = await request.post('/forum/like', {
      targetType: 'comment',
      targetId: comment.id,
    })
    comment.liked = res.data
    comment.likeCount += res.data ? 1 : -1
  } catch {
    // ignore
  }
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
      parentId: commentForm.parentId,
      replyToUserId: commentForm.replyToUserId,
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
  } catch {
    // cancelled
  }
}

function goBack() {
  router.push('/student/forum')
}

onMounted(() => {
  fetchPost()
})
</script>

<template>
  <div class="page-container">
    <!-- 返回 -->
    <div class="back-link" @click="goBack">
      <el-icon :size="16"><ArrowLeft /></el-icon>
      返回论坛列表
    </div>

    <div v-loading="loading">
      <template v-if="post">
        <!-- 帖子正文 -->
        <div class="glass-card post-detail">
          <div class="post-head">
            <h1 class="post-title">{{ post.title }}</h1>
            <div class="post-meta">
              <span class="meta-author">
                <el-avatar :src="post.authorAvatarUrl" :size="28" />
                <span class="author-name">{{ post.authorName }}</span>
              </span>
              <span class="meta-info">
                <el-tag v-if="post.isPinned" type="danger" size="small" effect="dark">置顶</el-tag>
                <el-tag size="small" effect="plain">{{ post.category }}</el-tag>
                <span>{{ post.createTime }}</span>
                <span>{{ post.viewCount }} 次浏览</span>
              </span>
            </div>
          </div>

          <div class="post-content markdown-body" v-html="renderMarkdown(post.content)" />

          <div class="post-actions">
            <el-button
              :type="post.liked ? 'primary' : 'default'"
              :icon="post.liked ? '&#x2714;' : ''"
              size="small"
              @click="handleLike"
            >
              点赞 {{ post.likeCount }}
            </el-button>
            <el-button size="small" @click="startReply({ id: null, authorId: null })">
              <el-icon :size="14"><ChatDotSquare /></el-icon>
              评论
            </el-button>
          </div>
        </div>

        <!-- 评论区 -->
        <div class="comment-section">
          <h3 class="section-title">评论 ({{ post.commentCount }})</h3>

          <div v-if="post.comments && post.comments.length > 0" class="comment-list">
            <div
              v-for="comment in post.comments"
              :key="comment.id"
              class="comment-item"
              :style="{ paddingLeft: comment.depth * 24 + 'px' }"
            >
              <div class="comment-card" :class="{ deleted: comment.isDeleted }">
                <div class="comment-head">
                  <span class="comment-author">
                    <el-avatar :src="comment.authorAvatarUrl" :size="22" />
                    <span class="author-name">{{ comment.authorName }}</span>
                    <span v-if="comment.replyToUserName" class="reply-to">
                      回复 @{{ comment.replyToUserName }}
                    </span>
                  </span>
                  <span class="comment-time">{{ comment.createTime }}</span>
                </div>
                <div class="comment-body">
                  <template v-if="comment.isDeleted">
                    <span class="deleted-text">{{ comment.content }}</span>
                  </template>
                  <template v-else>
                    <div class="markdown-body" v-html="renderMarkdown(comment.content)" />
                  </template>
                </div>
                <div v-if="!comment.isDeleted" class="comment-actions">
                  <el-button link size="small" @click="handleCommentLike(comment)">
                    {{ comment.liked ? '已赞' : '点赞' }} {{ comment.likeCount }}
                  </el-button>
                  <el-button link size="small" @click="startReply(comment)">回复</el-button>
                  <el-button link size="small" type="danger" @click="handleDeleteComment(comment)">删除</el-button>
                </div>
              </div>
            </div>
          </div>
          <div v-else class="empty-comments">
            <el-empty description="暂无评论，来发表第一条评论吧" :image-size="80" />
          </div>
        </div>

        <!-- 评论输入区 -->
        <div class="comment-input-wrapper">
          <div v-if="replyTarget" class="reply-hint">
            回复 @{{ replyTarget.authorName }}
            <el-button link size="small" @click="cancelReply">取消</el-button>
          </div>
          <el-input
            id="reply-input"
            v-model="commentForm.content"
            type="textarea"
            :rows="3"
            placeholder="写下你的评论...（支持 Markdown）"
          />
          <div class="comment-submit">
            <el-button type="primary" :loading="submittingComment" @click="handleSubmitComment">
              发表评论
            </el-button>
          </div>
        </div>
      </template>
    </div>
  </div>
</template>

<style scoped>
.back-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 14px;
  color: var(--color-primary);
  cursor: pointer;
  margin-bottom: 16px;
}

.back-link:hover {
  text-decoration: underline;
}

.post-detail {
  padding: 28px 32px;
  margin-bottom: 24px;
}

.post-head {
  margin-bottom: 20px;
}

.post-title {
  font-size: 22px;
  font-weight: 700;
  color: var(--color-text-primary);
  margin: 0 0 12px 0;
}

.post-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.meta-author {
  display: flex;
  align-items: center;
  gap: 8px;
}

.author-name {
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-regular);
}

.meta-info {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: var(--color-text-secondary);
}

.post-content {
  padding: 16px 0;
  border-top: 1px solid var(--color-border);
  border-bottom: 1px solid var(--color-border);
  margin-bottom: 16px;
}

.post-actions {
  display: flex;
  gap: 8px;
}

/* 评论区 */
.comment-section {
  margin-bottom: 20px;
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0 0 16px 0;
}

.comment-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.comment-card {
  padding: 14px 18px;
  background: var(--color-bg-elevated, rgba(255, 255, 255, 0.6));
  border-radius: 10px;
  border: 1px solid var(--color-border);
}

.comment-card.deleted {
  opacity: 0.5;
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
  gap: 6px;
  font-size: 13px;
}

.reply-to {
  color: var(--color-text-secondary);
  font-size: 12px;
}

.comment-time {
  font-size: 12px;
  color: var(--color-text-placeholder);
}

.comment-body {
  font-size: 14px;
  line-height: 1.6;
  color: var(--color-text-regular);
}

.deleted-text {
  color: var(--color-text-placeholder);
  font-style: italic;
}

.comment-actions {
  display: flex;
  gap: 4px;
  margin-top: 8px;
}

.empty-comments {
  padding: 40px 0;
}

/* 评论输入 */
.comment-input-wrapper {
  padding: 16px 0;
}

.reply-hint {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: var(--color-text-secondary);
  margin-bottom: 8px;
}

.comment-submit {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

/* Markdown rendering */
.markdown-body {
  font-size: 14px;
  line-height: 1.7;
  color: var(--color-text-regular);
}

.markdown-body :deep(h1),
.markdown-body :deep(h2),
.markdown-body :deep(h3) {
  margin-top: 16px;
  margin-bottom: 8px;
}

.markdown-body :deep(p) {
  margin-bottom: 8px;
}

.markdown-body :deep(pre) {
  background: #f6f8fa;
  border-radius: 6px;
  padding: 12px 16px;
  overflow-x: auto;
}

.markdown-body :deep(code) {
  font-family: 'Consolas', 'Monaco', monospace;
  font-size: 13px;
}

.markdown-body :deep(blockquote) {
  border-left: 4px solid var(--color-border);
  padding-left: 12px;
  color: var(--color-text-secondary);
  margin: 8px 0;
}

.markdown-body :deep(img) {
  max-width: 100%;
}
</style>
