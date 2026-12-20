<script setup lang="ts">

import { ref, onMounted } from 'vue';
import {useRoute, useRouter} from "vue-router";
// jwtStore 의 인스턴스를 그대로 사용해야 Authorization 헤더를 붙이는 인터셉터가 적용됨
// (axiosRequest.create(...) 로 새로 만들면 인터셉터가 복사되지 않아 토큰이 전송되지 않음 → 403)
import apiClient from "@/stores/jwtStore.ts";
import { useAuthStore } from '@/stores/authStore.ts';
const authStore = useAuthStore();
const router = useRouter();
let routeInfo = useRoute();



interface NoticeForm {
  title: string;
  content: string;
  important: boolean; // 중요공지 여부 (체크박스)
}
const noticeForm = ref<NoticeForm>({
    title: '',
    content: '',
  important: false
});

onMounted(() => {
});


const goToList = () => {
  router.push({ name: 'notice' }); // 라우터에 정의된 공지 목록 이름
};

const createNotice = async () => {

  if (!isLoggedIn()) {
    alert("로그인이 필요합니다.");
    return;
  }

  if (!isAdmin()) {
    alert("관리자만 새소식을 작성할 수 있습니다.");
    return;
  }

  try {
    const response = await apiClient.post('/notice', {
      title: noticeForm.value.title,
      content: noticeForm.value.content,
      importantYn: noticeForm.value.important ? 'Y' : 'N'
    });

    if (response.status === 200 || response.status === 201) { // 백엔드는 ResponseEntity.ok() → 200
      alert("새소식이 등록되었습니다.");
      goToList();
    } else {
      alert("새소식 등록에 실패했습니다.");
    }
  } catch (error) {
    console.error('공지사항 등록 실패:', error);
    alert('새소식 등록 중 오류가 발생했습니다.');
  }
};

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

const isAdmin = () => authStore.isAdmin;

const isLoggedIn = () => {
  return !!localStorage.getItem("accessToken");
};

</script>

<template>
  <div class="container">
    <div class="page-header">
      <h1>새소식 작성</h1>
      <router-link :to="{name: 'notice'}" class="btn btn-outline">
        <i class="fas fa-arrow-left"></i>
        목록으로
      </router-link>
    </div>

    <form id="writeNoticeForm" class="write-form">
      <div class="form-card">
        <div class="form-group">
          <label for="noticeTitle">제목</label>
          <input type="text" id="noticeTitle" v-model="noticeForm.title" placeholder="새소식 제목을 입력하세요" required>
        </div>

        <div class="form-group">
          <label for="noticeContent">내용</label>
          <textarea id="noticeContent" placeholder="새소식 내용을 입력하세요" v-model="noticeForm.content" required></textarea>
        </div>

        <div class="form-group form-check">
          <label class="checkbox-label" for="noticeImportant">
            <input type="checkbox" id="noticeImportant" v-model="noticeForm.important">
            중요 공지로 표시 <span class="hint">(목록과 상세 화면에 '중요' 배지가 표시됩니다)</span>
          </label>
        </div>
      </div>

      <div class="form-actions">
        <router-link :to="{name: 'notice'}" class="btn btn-outline">취소</router-link>
        <button type="submit" class="btn btn-danger" @click.prevent="createNotice">
          <i class="fas fa-save"></i>
          공지 등록
        </button>
      </div>
    </form>
  </div>
</template>

<style scoped>
.form-check {
  margin-top: 0.5rem;
}
.checkbox-label {
  display: inline-flex;
  align-items: center;
  gap: 0.5rem;
  cursor: pointer;
  font-weight: 500;
}
.checkbox-label input[type="checkbox"] {
  width: 1rem;
  height: 1rem;
  cursor: pointer;
}
.checkbox-label .hint {
  font-size: 0.8rem;
  font-weight: 400;
  opacity: 0.7;
}
</style>