<script setup lang="ts">

import { ref, onMounted } from 'vue';
import { useRoute, useRouter } from "vue-router";
// jwtStore 의 인스턴스를 그대로 사용해야 Authorization 헤더 인터셉터가 적용됨
import apiClient from "@/stores/jwtStore.ts";
import { useAuthStore } from '@/stores/authStore.ts';

const authStore = useAuthStore();
const router = useRouter();
const route = useRoute();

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

const noticeId = route.params.noticeId as string;

const isAdmin = () => authStore.isAdmin;

// 기존 공지 내용을 불러와 폼에 채움
const fetchNotice = async () => {
  try {
    // 수정 화면에서 불러올 때는 조회수를 올리지 않음
    const response = await apiClient.get('/notice/' + noticeId, { params: { countView: false } });
    noticeForm.value.title = response.data.title;
    noticeForm.value.content = response.data.content;
    noticeForm.value.important = response.data.importantYn === 'Y';
  } catch (error) {
    console.error('공지사항 조회 실패:', error);
    alert('새소식을 불러오지 못했습니다.');
    goToDetail();
  }
};

onMounted(() => {
  if (!isAdmin()) {
    alert("관리자만 새소식을 수정할 수 있습니다.");
    goToDetail();
    return;
  }
  fetchNotice();
});

const goToDetail = () => {
  router.push({ name: 'noticeDetail', params: { noticeId } });
};

const updateNotice = async () => {

  if (!noticeForm.value.title.trim() || !noticeForm.value.content.trim()) {
    alert("제목과 내용을 입력해주세요.");
    return;
  }

  try {
    await apiClient.put('/notice/' + noticeId, {
      title: noticeForm.value.title,
      content: noticeForm.value.content,
      importantYn: noticeForm.value.important ? 'Y' : 'N'
    });

    alert("새소식이 수정되었습니다.");
    goToDetail();
  } catch (error: any) {
    console.error('공지사항 수정 실패:', error);
    if (error.response?.status === 403) {
      alert('수정 권한이 없습니다. 관리자 계정으로 다시 로그인해주세요.');
    } else {
      alert('새소식 수정 중 오류가 발생했습니다.');
    }
  }
};

</script>

<template>
  <div class="container">
    <div class="page-header">
      <h1>새소식 수정</h1>
      <button type="button" class="btn btn-outline" @click="goToDetail">
        <i class="fas fa-arrow-left"></i>
        돌아가기
      </button>
    </div>

    <form id="editNoticeForm" class="write-form">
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
        <button type="button" class="btn btn-outline" @click="goToDetail">취소</button>
        <button type="submit" class="btn btn-danger" @click.prevent="updateNotice">
          <i class="fas fa-save"></i>
          수정 완료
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
