<script setup lang="ts">

import { ref, computed, watch } from 'vue';
import { useRoute, useRouter } from "vue-router";
// import axios from "axios";
import axiosRequest from '@/stores/jwtStore.ts';
import { useAuthStore } from '@/stores/authStore.ts';
import ListSearchBar, { type ListSearchParams } from '@/components/ListSearchBar.vue';
import ListPagination from '@/components/ListPagination.vue';
import BoardTable, { type BoardRow } from '@/components/BoardTable.vue';
import { apiParamsFromQuery, emptyPage, parsePage, searchFromQuery, PAGE_SIZE, type PageResult } from '@/utils/pagination.ts';
const authStore = useAuthStore();
const router = useRouter();
const route = useRoute();

interface Notice {
  noticeId: number;
  title: string;
  content: string;
  writerEmail?: string;
  regDt: string;
  memId: number;
  logInId: string;
  nickName: string;
  viewCnt: number;
  likeCnt: number;
  importantYn: string;
}

const pageData = ref<PageResult<Notice>>(emptyPage<Notice>());
const noticeList = computed(() => pageData.value.content);

// 게시판 테이블용 데이터 (번호 / 제목 / 등록자 / 등록일)
const boardRows = computed<BoardRow[]>(() => noticeList.value.map((n) => ({
  id: n.noticeId,
  title: n.title,
  writer: n.nickName || n.writerEmail,
  regDt: n.regDt,
  important: n.importantYn === 'Y',
})));
const loading = ref(false);

const getNotices = async () => {

  loading.value = true;
  axiosRequest.get('/notice', {
    params: apiParamsFromQuery(route.query) // { title, writer, startDate, endDate, page(0부터), size }
  })
    .then((response) => {
      const result = parsePage<Notice>(response.data);
      // 삭제 등으로 현재 페이지가 비었으면 마지막 페이지로 이동
      if (result.content.length === 0 && result.totalPages > 0 && result.page >= result.totalPages) {
        onPageChange(result.totalPages - 1);
        return;
      }
      pageData.value = result;
    })
    .catch((error) => {
      console.error('공지사항 목록 조회 실패:', error);
      alert('새소식 목록을 불러오는 데 실패했습니다.');
    })
    .finally(() => {
      loading.value = false;
    });
};

// ---------- 검색 / 페이지 (URL 쿼리가 기준) ----------
// 검색 조건과 페이지 번호를 URL(?page=2&title=..)에 담아두므로
// 새로고침, 뒤로가기, 링크 공유 시에도 같은 목록이 보임
const searchInitial = computed(() => searchFromQuery(route.query));
const isSearching = () => Object.keys(searchInitial.value).length > 0;

const onSearch = (params: ListSearchParams) => {
  const query = { ...params }; // 새 검색은 항상 1페이지부터 (page 생략 = 1페이지)
  if (JSON.stringify(query) === JSON.stringify(route.query)) {
    getNotices(); // URL 이 같으면 watch 가 동작하지 않으므로 직접 다시 조회
  } else {
    router.push({ query });
  }
};

const onPageChange = (page: number) => {
  router.push({ query: { ...route.query, page: String(page + 1) } });
  window.scrollTo({ top: 0, behavior: 'smooth' });
};

// URL 쿼리가 바뀔 때마다(검색, 페이지 이동, 뒤로가기) 목록 다시 조회
// (상세 화면 등 다른 페이지로 이동할 때도 query 가 바뀌므로, 이 목록 화면일 때만 조회)
const listRouteName = route.name;
watch(() => route.query, () => {
  if (route.name === listRouteName) getNotices();
}, { immediate: true });

const goToDetail = (id: number) => {
  router.push({ name: 'noticeDetail', params: { noticeId: id } });
};

const goToEdit = (id: number) => {
  router.push({ name: 'noticeEdit', params: { noticeId: id } });
};

const deleteNotice = async (id: number) => {
  if (confirm('정말로 이 새소식을 삭제하시겠습니까?')) {
    try {
      await axiosRequest.delete(`/notice/${id}`); // 공용 인스턴스 → 토큰 자동 첨부
      alert('새소식이 삭제되었습니다.');
      getNotices(); // Refresh the list after deletion
    } catch (error) {
      console.error('Error deleting notice:', error);
      alert('새소식 삭제에 실패했습니다.');
    }
  }
};

const isAdmin = () => authStore.isAdmin;

const isLoggedIn = () => {
  return !!localStorage.getItem("accessToken");
};



</script>

<template>
  <div class="container">
    <div class="page-header">
      <h1>새소식</h1>
      <router-link v-if="isAdmin()" :to="{name: 'noticeCreate'}" class="btn btn-danger" id="adminBtn">
        <i class="fas fa-pen"></i>
        공지 작성
      </router-link>
    </div>
    <ListSearchBar :initial="searchInitial" @search="onSearch" />

    <BoardTable
        :rows="boardRows"
        :page="pageData.page"
        :size="PAGE_SIZE"
        :total-elements="pageData.totalElements"
        :loading="loading"
        :empty-text="isSearching() ? '검색 결과가 없습니다.' : '등록된 새소식이 없습니다.'"
        @select="goToDetail"
    >
      <!-- 관리자에게만 수정/삭제 칸 표시 -->
      <template v-if="isAdmin()" #actions="{ row }">
        <div class="admin-actions">
          <button class="admin-action-btn" @click="goToEdit(row.id)" title="수정">
            <i class="fas fa-edit"></i>
          </button>
          <button class="admin-action-btn delete" @click="deleteNotice(row.id)" title="삭제">
            <i class="fas fa-trash"></i>
          </button>
        </div>
      </template>
    </BoardTable>

    <ListPagination
        :page="pageData.page"
        :total-pages="pageData.totalPages"
        :total-elements="pageData.totalElements"
        @change="onPageChange"
    />
  </div>
</template>

<style scoped>
.admin-actions {
  display: inline-flex;
  gap: 0.25rem;
}

.admin-action-btn {
  background: none;
  border: none;
  color: #9ca3af;
  cursor: pointer;
  padding: 0.35rem 0.45rem;
  border-radius: 0.375rem;
  transition: all 0.2s;
}

.admin-action-btn:hover {
  background-color: #374151;
  color: white;
}

.admin-action-btn.delete:hover {
  background-color: rgba(220, 38, 38, 0.2);
  color: #f87171;
}
</style>
