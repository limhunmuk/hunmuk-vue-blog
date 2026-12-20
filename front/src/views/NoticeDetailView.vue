<script setup lang="ts">

import { ref, onMounted, watch } from 'vue';
import {useRoute, useRouter} from "vue-router";
import axiosRequest from "@/stores/jwtStore.ts";
import { useAuthStore } from '@/stores/authStore.ts';
import { useUiStore } from '@/stores/uiStore.ts';
import { errorMessage } from '@/utils/apiError.ts';
const authStore = useAuthStore();
const uiStore = useUiStore();
const router = useRouter();
let routeInfo = useRoute();

interface Notice {
  noticeId: number | string;
  title: string;
  content: string;
  writerEmail?: string;
  regDt: string;
  memId: number;
  nickName: string;
  logInId: string;
  viewCnt: number;
  likeCnt: number;
  liked: boolean;   // 내가 좋아요를 눌렀는지 (서버 판단)
  importantYn: string;
}

const noticeDetail = ref<Notice | null>(null);

const fetchNotice = async () => {
  if (!routeInfo.params.noticeId) {
      alert('새소식 ID가 없습니다.');
      return;
  }
  axiosRequest.get('/notice/' + routeInfo.params.noticeId, {
  })
    .then((response) => {
      noticeDetail.value = response.data;
      console.log("공지사항 상세:", noticeDetail.value);
    })
    .catch((error) => {
      console.error('공지사항 상세 조회 실패:', error);
      console.log(error.status);
      if( error.response && error.response.status === 403) {
        router.push({ name: 'home' });
      }
    });
};

onMounted(() => {
  fetchNotice();
});

const goToDetail = (id: number) => {
  router.push({ name: 'noticeDetail', params: { noticeId: id } });
};

const goToEdit = (id: number | string) => {
  router.push({ name: 'noticeEdit', params: { noticeId: id } });
};

const goToList = () => {
  router.push({ name: 'notice' });
};

const deleteNotice = async (id: number | string) => {
  if (confirm('정말로 이 새소식을 삭제하시겠습니까?')) {
    axiosRequest.delete('/notice/' + id, {
    })
      .then((response) => {
        if (response.status === 200 || response.status === 204) { // 서버는 ResponseEntity.ok() → 200
          alert('새소식이 삭제되었습니다.');
          goToList();
        } else {
          alert('새소식 삭제에 실패했습니다.');
        }
      })
      .catch((error) => {
        console.error('공지사항 삭제 실패:', error);
        alert('새소식 삭제에 실패했습니다.');
      });
  }
};

const formatDate = (dateString?: string) => {
  if (!dateString) return '';
  const date = new Date(dateString);
  return date.toLocaleDateString('ko-KR', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  });
};

const isAdmin = () => authStore.isAdmin;

const isLoggedIn = () => {
  return !!localStorage.getItem("accessToken");
};

// 좋아요 / 취소 (토글). 비로그인이면 로그인 창 → 로그인 후 아래 watch 가 좋아요 상태를 다시 불러옴
const liking = ref(false);
const handleLike = async () => {
  if (!noticeDetail.value || liking.value) return;
  if (!authStore.isLoggedIn) {
    if (confirm('좋아요는 로그인 후 누를 수 있습니다. 로그인할까요?')) {
      uiStore.openLogin(routeInfo.fullPath);
    }
    return;
  }

  liking.value = true;
  try {
    const { data } = await axiosRequest.post(`/notice/${noticeDetail.value.noticeId}/like`);
    noticeDetail.value.liked = data.liked;
    noticeDetail.value.likeCnt = data.likeCnt;
  } catch (error) {
    alert(errorMessage(error, '좋아요 처리 중 오류가 발생했습니다.'));
  } finally {
    liking.value = false;
  }
};

// 로그인/로그아웃 시 좋아요 상태 다시 확인 (조회수는 올리지 않음)
watch(() => authStore.isLoggedIn, async () => {
  if (!noticeDetail.value) return;
  try {
    const { data } = await axiosRequest.get(`/notice/${noticeDetail.value.noticeId}`, { params: { countView: false } });
    noticeDetail.value.liked = data.liked;
    noticeDetail.value.likeCnt = data.likeCnt;
  } catch {
    // 상태 갱신 실패는 무시 (화면은 그대로)
  }
});

</script>

<template>
  <div class="container">
    <div class="page-header">
      <router-link :to="{name : 'notice'}" class="btn btn-outline">
        <i class="fas fa-arrow-left"></i>
        목록으로
      </router-link>

      <div v-if="isAdmin() && noticeDetail" class="post-actions" id="adminActions">
        <button class="btn btn-outline" id="btnEditNotice" @click="goToEdit(noticeDetail.noticeId)">
          <i class="fas fa-edit"></i>
          수정
        </button>
        <button class="btn btn-danger" id="btnDeleteNotice" @click="deleteNotice(noticeDetail.noticeId)">
          <i class="fas fa-trash"></i>
          삭제
        </button>
      </div>
    </div>

    <article id="noticeDetail">
      <header>
        <div style="display: flex; align-items: center; justify-content: space-between; margin-bottom: 1rem;">
          <h1>{{ noticeDetail?.title }}</h1>
          <span class="important-badge" v-if="noticeDetail?.importantYn === 'Y'">중요 공지</span>
        </div>
        <div class="notice-meta">
          <div class="meta-left" style="margin-bottom: 1rem;">
            <span>
              {{ noticeDetail?.nickName || noticeDetail?.writerEmail }}
              <span v-if="noticeDetail?.nickName && noticeDetail?.writerEmail" class="writer-email">({{ noticeDetail.writerEmail }})</span>
            </span>
            <span>{{ formatDate(noticeDetail?.regDt) }}</span>
          </div>
          <div class="meta-right">
            <span><i class="fas fa-eye"></i> 조회수 {{noticeDetail?.viewCnt}}</span>
            <span><i class="fas fa-heart"></i> 좋아요수 {{noticeDetail?.likeCnt}}</span>
          </div>
        </div>
      </header>

      <div class="notice-content-detail" >
        {{ noticeDetail?.content }}
      </div>

      <footer class="notice-footer">
        <button
            class="btn btn-outline btn-like"
            :class="{ liked: noticeDetail?.liked }"
            :disabled="liking"
            :aria-pressed="!!noticeDetail?.liked"
            @click="handleLike"
        >
          <i :class="noticeDetail?.liked ? 'fas fa-heart' : 'far fa-heart'"></i>
          {{ noticeDetail?.liked ? '좋아요 취소' : '좋아요' }} ({{ noticeDetail?.likeCnt || 0 }})
        </button>
      </footer>
    </article>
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

</style>