<script setup lang="ts">
/**
 * 게시물 등록 / 수정 화면 (하나의 화면으로 두 가지 모드)
 *  - /post/new           → 등록
 *  - /post/:postId/edit  → 수정 (작성자 본인 또는 관리자만)
 * 로그인 여부는 라우터 가드(meta.requiresAuth)에서 먼저 확인한다.
 */
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import apiClient from '@/stores/jwtStore.ts';
import { useAuthStore } from '@/stores/authStore.ts';
import { errorMessage } from '@/utils/apiError.ts';

const TITLE_MAX = 100;

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();

const postId = computed(() => route.params.postId as string | undefined);
const isEdit = computed(() => !!postId.value);

const title = ref('');
const content = ref('');
const loading = ref(false);
const saving = ref(false);

// 수정 모드: 기존 글 불러오기 + 작성자 확인
const fetchPost = async () => {
  loading.value = true;
  try {
    const { data } = await apiClient.get('/post/' + postId.value, { params: { countView: false } });
    const isOwner = data.mine === true; // 서버가 로그인 사용자와 작성자를 비교한 결과
    if (!isOwner && !authStore.isAdmin) {
      alert('본인이 작성한 글만 수정할 수 있습니다.');
      router.replace({ name: 'postDetail', params: { postId: postId.value } });
      return;
    }
    title.value = data.title ?? '';
    content.value = data.content ?? '';
  } catch (error) {
    alert(errorMessage(error, '질문을 불러오지 못했습니다.'));
    router.replace({ name: 'post' });
  } finally {
    loading.value = false;
  }
};

onMounted(() => {
  if (isEdit.value) fetchPost();
});

const isDirty = () => title.value.trim() !== '' || content.value.trim() !== '';

const cancel = () => {
  if (!isEdit.value && isDirty() && !confirm('작성 중인 내용이 사라집니다. 취소할까요?')) return;
  if (isEdit.value) {
    router.push({ name: 'postDetail', params: { postId: postId.value } });
  } else {
    router.push({ name: 'post' });
  }
};

const submit = async () => {
  if (!title.value.trim()) {
    alert('제목을 입력해주세요.');
    return;
  }
  if (!content.value.trim()) {
    alert('내용을 입력해주세요.');
    return;
  }

  saving.value = true;
  const body = { title: title.value.trim(), content: content.value };
  try {
    if (isEdit.value) {
      await apiClient.put('/post/' + postId.value, body);
      alert('질문이 수정되었습니다.');
      router.push({ name: 'postDetail', params: { postId: postId.value } });
    } else {
      const { data: newId } = await apiClient.post('/post', body); // 응답: 새 글 ID
      alert('질문이 등록되었습니다.');
      router.push({ name: 'postDetail', params: { postId: String(newId) } });
    }
  } catch (error) {
    alert(errorMessage(error, isEdit.value ? '질문 수정에 실패했습니다.' : '질문 등록에 실패했습니다.'));
  } finally {
    saving.value = false;
  }
};
</script>

<template>
  <div class="container">
    <div class="page-header">
      <h1>{{ isEdit ? '질문 수정' : '질문하기' }}</h1>
      <button type="button" class="btn btn-outline" @click="cancel">
        <i class="fas fa-arrow-left"></i>
        {{ isEdit ? '돌아가기' : '목록으로' }}
      </button>
    </div>

    <form class="write-form" :class="{ 'is-loading': loading }" @submit.prevent="submit">
      <div class="form-card">
        <div class="form-group">
          <div class="label-row">
            <label for="postTitle">제목</label>
            <span class="counter" :class="{ over: title.length > TITLE_MAX }">{{ title.length }} / {{ TITLE_MAX }}</span>
          </div>
          <input id="postTitle" type="text" v-model="title" :maxlength="TITLE_MAX" placeholder="제목을 입력하세요" required>
        </div>

        <div class="form-group">
          <label for="postContent">내용</label>
          <textarea id="postContent" v-model="content" placeholder="내용을 입력하세요" rows="14" required></textarea>
        </div>
      </div>

      <div class="form-actions">
        <button type="button" class="btn btn-outline" @click="cancel">취소</button>
        <button type="submit" class="btn btn-primary" :disabled="saving || loading">
          <i class="fas" :class="saving ? 'fa-spinner fa-spin' : 'fa-save'"></i>
          {{ isEdit ? '수정 완료' : '등록' }}
        </button>
      </div>
    </form>
  </div>
</template>

<style scoped>
.write-form.is-loading {
  opacity: 0.5;
  pointer-events: none;
}

.label-row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
}

.counter {
  font-size: 0.75rem;
  color: #6b7280;
  font-variant-numeric: tabular-nums;
}

.counter.over {
  color: #f87171;
}

textarea {
  min-height: 18rem;
  resize: vertical;
  line-height: 1.7;
}

button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
</style>
