<script setup lang="ts">

import { ref, computed, onMounted, watch } from 'vue';
import {useRoute, useRouter} from "vue-router";
import axiosRequest from "@/stores/jwtStore.ts";
import { useAuthStore } from '@/stores/authStore.ts';
import { errorMessage } from '@/utils/apiError.ts';
import PostComments from '@/components/PostComments.vue';
import { useUiStore } from '@/stores/uiStore.ts';
const apiClient = axiosRequest;
const authStore = useAuthStore();
const uiStore = useUiStore();
const router = useRouter();
let routeInfo = useRoute();

interface Post {
  postId: number | string;
  title: string;
  content: string;
  regDt: string;
  modDt: string;
  likeCnt: number;
  viewCnt: number;
  memId: number;
  writerEmail: string | null; // 서버에서 일부 가려서 내려줌
  mine: boolean;              // 내가 쓴 글 여부 (서버 판단)
  liked: boolean;             // 내가 좋아요를 눌렀는지 (서버 판단)
  nickName: string;
}

const postDetail = ref<Post | null>(null);

// 수정/삭제 버튼: 작성자 본인 또는 관리자에게만 표시 (서버에서도 한 번 더 확인)
const canManage = computed(() =>
    !!postDetail.value && authStore.isLoggedIn &&
    (postDetail.value.mine || authStore.isAdmin)
);

// 수정한 적이 있으면 (수정됨) 표시 (수정일시가 등록일시보다 1분 이상 뒤)
const isModified = computed(() => {
  const p = postDetail.value;
  if (!p?.modDt || !p?.regDt) return false;
  return new Date(p.modDt).getTime() - new Date(p.regDt).getTime() > 60 * 1000;
});

const fetchPostDetail = async () => {
  axiosRequest.get('/post/' + routeInfo.params.postId, {
  })
    .then((response) => {
      postDetail.value = response.data;
      console.log("게시물 상세:", postDetail.value);
    })
    .catch((error) => {
      console.error('상세 조회 실패:', error);
      alert(errorMessage(error, '질문을 불러오지 못했습니다.'));
      router.replace({ name: 'post' });
    });
};

onMounted(() => {
  fetchPostDetail();
});

const goToEdit = (id?: number | string) => {
  router.push({ name: 'postEdit', params: { postId: id } });
};

// 목록에서 들어왔으면 뒤로가기 (보던 페이지/검색 조건 유지), 아니면 목록 첫 페이지로
const goBack = () => {
  const back = (window.history.state as { back?: string } | null)?.back;
  if (back && back.startsWith('/post') && !back.includes('/edit') && back !== '/post/new') {
    router.back();
  } else {
    goToList();
  }
};

const goToList = () => {
  router.push({ name: 'post' });
};

const deletePost = async (id?: number | string) => {
  if (!id) return;
  if (!confirm('정말로 삭제하시겠습니까?\n삭제한 글은 되돌릴 수 없습니다.')) return;
  try {
    await apiClient.delete(`/post/${id}`);
    alert('삭제되었습니다.');
    goToList();
  } catch (error) {
    console.error('삭제 실패:', error);
    alert(errorMessage(error, '삭제에 실패했습니다.'));
  }
};

// 좋아요 / 취소 (토글). 비로그인이면 로그인 창 → 로그인 후 아래 watch 가 좋아요 상태를 다시 불러옴
const liking = ref(false);
const handleLike = async () => {
  if (!postDetail.value || liking.value) return;
  if (!authStore.isLoggedIn) {
    if (confirm('좋아요는 로그인 후 누를 수 있습니다. 로그인할까요?')) {
      uiStore.openLogin(routeInfo.fullPath);
    }
    return;
  }

  liking.value = true;
  try {
    const { data } = await apiClient.post(`/post/${postDetail.value.postId}/like`);
    postDetail.value.liked = data.liked;
    postDetail.value.likeCnt = data.likeCnt;
  } catch (error) {
    alert(errorMessage(error, '좋아요 처리 중 오류가 발생했습니다.'));
  } finally {
    liking.value = false;
  }
};

// 로그인/로그아웃 시 좋아요 상태·수정 권한 다시 확인 (조회수는 올리지 않음)
watch(() => authStore.isLoggedIn, async () => {
  if (!postDetail.value) return;
  try {
    const { data } = await apiClient.get(`/post/${postDetail.value.postId}`, { params: { countView: false } });
    postDetail.value.liked = data.liked;
    postDetail.value.likeCnt = data.likeCnt;
    postDetail.value.mine = data.mine;
  } catch {
    // 상태 갱신 실패는 무시 (화면은 그대로)
  }
});

const formatDate = (dateString: string) => {
  const date = new Date(dateString);
  return date.toLocaleDateString('ko-KR', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  });
};

function formatDateTime(date: string | Date): string {
  return new Date(date).toLocaleString('ko-KR', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  })
}

</script>

<template>
  <div class="container">

    <div class="page-header">
      <a href="#" class="btn btn-outline" @click.prevent="goBack">
        <i class="fas fa-arrow-left"></i>
        목록으로
      </a>

      <div v-if="canManage" class="post-actions" id="postActions">
        <button class="btn btn-outline" id="editBtn" @click="goToEdit(postDetail?.postId)">
          <i class="fas fa-edit"></i>
          수정
        </button>
        <button class="btn btn-danger" id="deleteBtn" @click="deletePost(postDetail?.postId)">
          <i class="fas fa-trash"></i>
          삭제
        </button>
      </div>
    </div>

    <article class="post-detail" id="postDetail">
      <header>
        <h1>{{ postDetail?.title }}</h1>
        <div class="post-meta">
          <div class="meta-left">
            <span>
              {{ postDetail?.nickName || postDetail?.writerEmail }}
              <span v-if="postDetail?.nickName && postDetail?.writerEmail" class="writer-email">({{ postDetail.writerEmail }})</span>
            </span>
            <span v-if="postDetail?.regDt">{{ formatDateTime(postDetail.regDt) }}</span>
            <span v-if="isModified">(수정됨)</span>
          </div>
          <div class="meta-right">
            <span><i class="fas fa-eye"></i> {{ postDetail?.viewCnt || 0 }}</span>
            <span><i class="fas fa-heart"></i> {{ postDetail?.likeCnt || 0 }}</span>
          </div>
        </div>
      </header>

      <!-- 사용자가 입력한 글이므로 v-html 대신 텍스트로 출력 (스크립트 삽입 방지), 줄바꿈은 CSS 로 유지 -->
      <div class="post-content-detail">{{ postDetail?.content }}</div>

      <footer class="post-footer">
        <button
            class="btn btn-outline btn-like"
            :class="{ liked: postDetail?.liked }"
            :disabled="liking"
            :aria-pressed="!!postDetail?.liked"
            @click="handleLike"
        >
          <i :class="postDetail?.liked ? 'fas fa-heart' : 'far fa-heart'"></i>
          {{ postDetail?.liked ? '좋아요 취소' : '좋아요' }} ({{ postDetail?.likeCnt || 0 }})
        </button>
      </footer>
    </article>

    <!-- 댓글 / 대댓글 -->
    <PostComments v-if="postDetail" :post-id="postDetail.postId" />
  </div>
</template>

<style scoped>
.btn-like.liked {
  color: #f87171;
  border-color: #f87171;
}

.btn-like.liked i {
  animation: like-pop 0.25s ease-out;
}

@keyframes like-pop {
  0% { transform: scale(1); }
  50% { transform: scale(1.35); }
  100% { transform: scale(1); }
}

.writer-email {
  margin-left: 0.25rem;
  font-size: 0.85em;
  opacity: 0.7;
}
.post-content-detail {
  white-space: pre-wrap;
  word-break: break-word;
}
</style>
