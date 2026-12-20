<script setup lang="ts">
/**
 * 게시물 댓글 / 대댓글
 *
 *  ┌ 댓글 작성 폼 (비로그인이면 로그인 안내)
 *  ├ 댓글
 *  │   ↳ 대댓글   (대댓글은 1단계까지만. 대댓글에 답글을 달면 같은 댓글 아래에 @닉네임 으로 달림)
 *  └ ...
 *
 * - 수정/삭제 버튼은 작성자 본인 또는 관리자에게만 표시 (서버에서도 확인)
 * - 대댓글이 있는 댓글을 삭제하면 "삭제된 댓글입니다" 로 표시되고 대댓글은 유지
 * - Ctrl(⌘) + Enter 로 등록
 */
import { computed, onMounted, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import apiClient from '@/stores/jwtStore.ts';
import { useAuthStore } from '@/stores/authStore.ts';
import { useUiStore } from '@/stores/uiStore.ts';
import { errorMessage } from '@/utils/apiError.ts';

interface Comment {
  commentId: number;
  parentId: number | null;
  content: string | null;
  deleted: boolean;
  writerEmail: string | null; // 서버에서 일부 가려서 내려줌 (lim******@gmail.com)
  mine: boolean;              // 내가 쓴 댓글 여부 (서버 판단)
  nickName: string | null;
  regDt: string;
  modDt: string | null;
  replies: Comment[];
}

const MAX_LENGTH = 1000;

const props = defineProps<{ postId: number | string }>();
const emit = defineEmits<{ (e: 'count', count: number): void }>();

const route = useRoute();
const authStore = useAuthStore();
const uiStore = useUiStore();

const comments = ref<Comment[]>([]);
const loading = ref(false);

// 댓글 수: 삭제되지 않은 댓글 + 대댓글
const totalCount = computed(() =>
    comments.value.reduce((sum, c) => sum + (c.deleted ? 0 : 1) + c.replies.length, 0)
);
watch(totalCount, (n) => emit('count', n));

const fetchComments = async () => {
  loading.value = true;
  try {
    const { data } = await apiClient.get(`/post/${props.postId}/comments`);
    comments.value = Array.isArray(data) ? data : [];
  } catch (error) {
    console.error('댓글 조회 실패:', error);
  } finally {
    loading.value = false;
  }
};

onMounted(fetchComments);
watch(() => props.postId, fetchComments);

// ---------- 권한 ----------
const canManage = (c: Comment) =>
    authStore.isLoggedIn && !c.deleted && (c.mine || authStore.isAdmin);

const openLogin = () => uiStore.openLogin(route.fullPath);

// ---------- 새 댓글 ----------
const newContent = ref('');
const submitting = ref(false);

const submitComment = async () => {
  const content = newContent.value.trim();
  if (!content) return;
  submitting.value = true;
  try {
    await apiClient.post(`/post/${props.postId}/comments`, { content });
    newContent.value = '';
    await fetchComments();
  } catch (error) {
    alert(errorMessage(error, '댓글 등록에 실패했습니다.'));
  } finally {
    submitting.value = false;
  }
};

// ---------- 답글 ----------
const replyTargetId = ref<number | null>(null);   // 답글 폼을 열어둔 최상위 댓글 ID
const replyContent = ref('');

const openReply = (root: Comment, target: Comment = root) => {
  if (!authStore.isLoggedIn) {
    openLogin();
    return;
  }
  editingId.value = null;
  replyTargetId.value = root.commentId;
  // 대댓글에 답글 → @닉네임 을 앞에 붙여 누구에게 단 답글인지 표시
  replyContent.value = target !== root && target.nickName ? `@${target.nickName} ` : '';
};

const cancelReply = () => {
  replyTargetId.value = null;
  replyContent.value = '';
};

const submitReply = async (root: Comment) => {
  const content = replyContent.value.trim();
  if (!content) return;
  submitting.value = true;
  try {
    await apiClient.post(`/post/${props.postId}/comments`, { content, parentId: root.commentId });
    cancelReply();
    await fetchComments();
  } catch (error) {
    alert(errorMessage(error, '답글 등록에 실패했습니다.'));
  } finally {
    submitting.value = false;
  }
};

// ---------- 수정 ----------
const editingId = ref<number | null>(null);
const editContent = ref('');

const startEdit = (c: Comment) => {
  replyTargetId.value = null;
  editingId.value = c.commentId;
  editContent.value = c.content ?? '';
};

const cancelEdit = () => {
  editingId.value = null;
  editContent.value = '';
};

const submitEdit = async (c: Comment) => {
  const content = editContent.value.trim();
  if (!content) return;
  submitting.value = true;
  try {
    await apiClient.put(`/comments/${c.commentId}`, { content });
    cancelEdit();
    await fetchComments();
  } catch (error) {
    alert(errorMessage(error, '댓글 수정에 실패했습니다.'));
  } finally {
    submitting.value = false;
  }
};

// ---------- 삭제 ----------
const removeComment = async (c: Comment) => {
  if (!confirm('이 댓글을 삭제하시겠습니까?')) return;
  try {
    await apiClient.delete(`/comments/${c.commentId}`);
    await fetchComments();
  } catch (error) {
    alert(errorMessage(error, '댓글 삭제에 실패했습니다.'));
  }
};

// ---------- 표시 ----------
const initial = (name: string | null) => (name || '?').trim().charAt(0).toUpperCase();

/** 방금 전 / n분 전 / n시간 전 / n일 전 / yyyy-MM-dd */
const timeAgo = (value: string) => {
  const d = new Date(value);
  if (isNaN(d.getTime())) return '';
  const sec = Math.floor((Date.now() - d.getTime()) / 1000);
  if (sec < 60) return '방금 전';
  if (sec < 3600) return `${Math.floor(sec / 60)}분 전`;
  if (sec < 86400) return `${Math.floor(sec / 3600)}시간 전`;
  if (sec < 86400 * 7) return `${Math.floor(sec / 86400)}일 전`;
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
};

const isModified = (c: Comment) =>
    !!c.modDt && new Date(c.modDt).getTime() - new Date(c.regDt).getTime() > 60 * 1000;

/** 내용 앞의 @닉네임 을 강조하기 위해 분리 */
const splitMention = (content: string | null) => {
  const text = content ?? '';
  const m = text.match(/^(@\S+)\s([\s\S]*)$/);
  return m ? { mention: m[1], body: m[2] } : { mention: '', body: text };
};

// v-focus: 답글 폼이 열리면 입력칸에 바로 커서 (끝으로 이동해서 @닉네임 뒤에 이어 쓰기)
const vFocus = {
  mounted(el: HTMLTextAreaElement) {
    el.focus();
    el.setSelectionRange(el.value.length, el.value.length);
  },
};

const onKeydown = (e: KeyboardEvent, submit: () => void) => {
  if (e.key === 'Enter' && (e.ctrlKey || e.metaKey)) {
    e.preventDefault();
    submit();
  }
};
</script>

<template>
  <section class="comments">
    <h3 class="comments-title">
      <i class="fas fa-comments"></i>
      댓글 <span class="count">{{ totalCount }}</span>
    </h3>

    <!-- 작성 폼 -->
    <div v-if="authStore.isLoggedIn" class="editor">
      <div class="avatar sm" aria-hidden="true">{{ initial(authStore.member?.nickName || authStore.member?.name || '') }}</div>
      <div class="editor-body">
        <textarea
            v-model="newContent"
            :maxlength="MAX_LENGTH"
            rows="3"
            placeholder="댓글을 남겨보세요"
            @keydown="onKeydown($event, submitComment)"
        ></textarea>
        <div class="editor-footer">
          <span class="hint">{{ newContent.length }} / {{ MAX_LENGTH }} · Ctrl+Enter 등록</span>
          <button type="button" class="btn btn-primary btn-sm" :disabled="submitting || !newContent.trim()" @click="submitComment">
            등록
          </button>
        </div>
      </div>
    </div>
    <div v-else class="login-box">
      <span>댓글을 작성하려면 로그인이 필요합니다.</span>
      <button type="button" class="btn btn-outline btn-sm" @click="openLogin">로그인</button>
    </div>

    <!-- 목록 -->
    <p v-if="!loading && comments.length === 0" class="empty">첫 댓글을 남겨보세요.</p>

    <ul class="comment-list" :class="{ 'is-loading': loading }">
      <li v-for="c in comments" :key="c.commentId" class="thread">
        <!-- 댓글 -->
        <div class="comment" :class="{ deleted: c.deleted }">
          <template v-if="c.deleted">
            <div class="avatar" aria-hidden="true"><i class="fas fa-ban"></i></div>
            <p class="deleted-text">삭제된 댓글입니다.</p>
          </template>
          <template v-else>
            <div class="avatar" aria-hidden="true">{{ initial(c.nickName || c.writerEmail) }}</div>
            <div class="comment-main">
              <div class="meta">
                <strong class="writer">{{ c.nickName || c.writerEmail }}</strong>
                <span v-if="c.nickName && c.writerEmail" class="writer-email">({{ c.writerEmail }})</span>
                <span v-if="c.mine" class="me-badge">나</span>
                <span class="time" :title="new Date(c.regDt).toLocaleString('ko-KR')">{{ timeAgo(c.regDt) }}</span>
                <span v-if="isModified(c)" class="time">(수정됨)</span>
              </div>

              <div v-if="editingId === c.commentId" class="inline-editor">
                <textarea v-model="editContent" :maxlength="MAX_LENGTH" rows="3" @keydown="onKeydown($event, () => submitEdit(c))"></textarea>
                <div class="inline-actions">
                  <button type="button" class="btn btn-outline btn-sm" @click="cancelEdit">취소</button>
                  <button type="button" class="btn btn-primary btn-sm" :disabled="submitting || !editContent.trim()" @click="submitEdit(c)">수정</button>
                </div>
              </div>
              <p v-else class="content">{{ c.content }}</p>

              <div v-if="editingId !== c.commentId" class="actions">
                <button type="button" class="link-btn" @click="openReply(c)"><i class="fas fa-reply"></i> 답글</button>
                <template v-if="canManage(c)">
                  <button type="button" class="link-btn" @click="startEdit(c)">수정</button>
                  <button type="button" class="link-btn danger" @click="removeComment(c)">삭제</button>
                </template>
              </div>
            </div>
          </template>
        </div>

        <!-- 대댓글 -->
        <ul v-if="c.replies.length || replyTargetId === c.commentId" class="replies">
          <li v-for="r in c.replies" :key="r.commentId" class="comment reply">
            <div class="avatar sm" aria-hidden="true">{{ initial(r.nickName || r.writerEmail) }}</div>
            <div class="comment-main">
              <div class="meta">
                <strong class="writer">{{ r.nickName || r.writerEmail }}</strong>
                <span v-if="r.nickName && r.writerEmail" class="writer-email">({{ r.writerEmail }})</span>
                <span v-if="r.mine" class="me-badge">나</span>
                <span class="time" :title="new Date(r.regDt).toLocaleString('ko-KR')">{{ timeAgo(r.regDt) }}</span>
                <span v-if="isModified(r)" class="time">(수정됨)</span>
              </div>

              <div v-if="editingId === r.commentId" class="inline-editor">
                <textarea v-model="editContent" :maxlength="MAX_LENGTH" rows="2" @keydown="onKeydown($event, () => submitEdit(r))"></textarea>
                <div class="inline-actions">
                  <button type="button" class="btn btn-outline btn-sm" @click="cancelEdit">취소</button>
                  <button type="button" class="btn btn-primary btn-sm" :disabled="submitting || !editContent.trim()" @click="submitEdit(r)">수정</button>
                </div>
              </div>
              <p v-else class="content">
                <span v-if="splitMention(r.content).mention" class="mention">{{ splitMention(r.content).mention }}</span>
                {{ splitMention(r.content).body }}
              </p>

              <div v-if="editingId !== r.commentId" class="actions">
                <button type="button" class="link-btn" @click="openReply(c, r)"><i class="fas fa-reply"></i> 답글</button>
                <template v-if="canManage(r)">
                  <button type="button" class="link-btn" @click="startEdit(r)">수정</button>
                  <button type="button" class="link-btn danger" @click="removeComment(r)">삭제</button>
                </template>
              </div>
            </div>
          </li>

          <!-- 답글 작성 폼 -->
          <li v-if="replyTargetId === c.commentId" class="reply-editor">
            <textarea
                v-model="replyContent"
                :maxlength="MAX_LENGTH"
                rows="2"
                placeholder="답글을 입력하세요"
                @keydown="onKeydown($event, () => submitReply(c))"
                v-focus
            ></textarea>
            <div class="inline-actions">
              <button type="button" class="btn btn-outline btn-sm" @click="cancelReply">취소</button>
              <button type="button" class="btn btn-primary btn-sm" :disabled="submitting || !replyContent.trim()" @click="submitReply(c)">답글 등록</button>
            </div>
          </li>
        </ul>
      </li>
    </ul>
  </section>
</template>

<style scoped>
.comments {
  margin-top: 2.5rem;
}

.comments-title {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  font-size: 1.15rem;
  font-weight: 600;
  margin-bottom: 1rem;
}

.comments-title .count {
  color: #60a5fa;
}

/* ---------- 작성 폼 ---------- */
.editor {
  display: flex;
  gap: 0.75rem;
  padding: 1rem;
  background-color: #1f2937;
  border: 1px solid #374151;
  border-radius: 0.75rem;
  margin-bottom: 1.5rem;
}

.editor-body {
  flex: 1;
  min-width: 0;
}

textarea {
  width: 100%;
  box-sizing: border-box;
  min-height: 0 !important; /* 전역 .form-group textarea 300px 영향 제거 */
  padding: 0.7rem 0.8rem;
  background-color: #111827;
  border: 1px solid #374151;
  border-radius: 0.5rem;
  color: #f9fafb;
  font: inherit;
  font-size: 0.9rem;
  line-height: 1.6;
  resize: vertical;
  transition: border-color 0.15s, box-shadow 0.15s;
}

textarea:focus {
  outline: none;
  border-color: #3b82f6;
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.2);
}

.editor-footer,
.inline-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 0.5rem;
  margin-top: 0.5rem;
}

.editor-footer {
  justify-content: space-between;
}

.hint {
  font-size: 0.75rem;
  color: #6b7280;
}

.btn-sm {
  padding: 0.4rem 0.9rem;
  font-size: 0.85rem;
}

.btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.login-box {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  padding: 1rem 1.25rem;
  margin-bottom: 1.5rem;
  border: 1px dashed #4b5563;
  border-radius: 0.75rem;
  color: #9ca3af;
  font-size: 0.9rem;
}

.empty {
  text-align: center;
  color: #6b7280;
  padding: 2rem 0;
  margin: 0;
}

/* ---------- 목록 ---------- */
.comment-list,
.replies {
  list-style: none;
  margin: 0;
  padding: 0;
}

.comment-list.is-loading {
  opacity: 0.5;
}

.thread {
  padding: 1rem 0;
  border-bottom: 1px solid #1f2937;
}

.thread:last-child {
  border-bottom: none;
}

.comment {
  display: flex;
  gap: 0.75rem;
}

.comment-main {
  flex: 1;
  min-width: 0;
}

.avatar {
  flex-shrink: 0;
  width: 2.25rem;
  height: 2.25rem;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 0.9rem;
  font-weight: 700;
  color: #fff;
  background: linear-gradient(135deg, #3b82f6, #8b5cf6);
}

.avatar.sm {
  width: 1.9rem;
  height: 1.9rem;
  font-size: 0.8rem;
}

.comment.deleted .avatar {
  background: #374151;
  color: #6b7280;
}

.deleted-text {
  margin: 0;
  align-self: center;
  color: #6b7280;
  font-style: italic;
  font-size: 0.9rem;
}

.meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 0.4rem;
  margin-bottom: 0.25rem;
}

.writer {
  font-size: 0.9rem;
  color: #f3f4f6;
}

.writer-email {
  font-size: 0.8rem;
  color: #9ca3af;
}

.me-badge {
  padding: 0 0.4rem;
  border-radius: 9999px;
  font-size: 0.7rem;
  font-weight: 600;
  background-color: rgba(59, 130, 246, 0.2);
  color: #93c5fd;
}

.time {
  font-size: 0.75rem;
  color: #6b7280;
}

.content {
  margin: 0;
  color: #d1d5db;
  font-size: 0.925rem;
  line-height: 1.65;
  white-space: pre-wrap;
  word-break: break-word;
}

.mention {
  color: #60a5fa;
  font-weight: 600;
}

.actions {
  display: flex;
  gap: 0.75rem;
  margin-top: 0.35rem;
}

.link-btn {
  background: none;
  border: none;
  padding: 0;
  font-size: 0.8rem;
  color: #9ca3af;
  cursor: pointer;
  transition: color 0.15s;
}

.link-btn:hover {
  color: #f9fafb;
}

.link-btn.danger:hover {
  color: #f87171;
}

.inline-editor {
  margin-top: 0.25rem;
}

/* ---------- 대댓글 ---------- */
.replies {
  margin: 0.75rem 0 0 1.25rem;
  padding-left: 1.25rem;
  border-left: 2px solid #374151;
  display: flex;
  flex-direction: column;
  gap: 0.9rem;
}

.reply-editor {
  padding-top: 0.25rem;
}

@media (max-width: 640px) {
  .replies {
    margin-left: 0.5rem;
    padding-left: 0.75rem;
  }
  .hint {
    display: none;
  }
}
</style>
