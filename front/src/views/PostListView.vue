
<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
// jwtStore 의 인스턴스를 그대로 사용해야 Authorization 헤더 인터셉터가 적용됨
import apiClient from "@/stores/jwtStore.ts";
import ListSearchBar, { type ListSearchParams } from '@/components/ListSearchBar.vue';
import ListPagination from '@/components/ListPagination.vue';
import BoardTable, { type BoardRow } from '@/components/BoardTable.vue';
import { apiParamsFromQuery, emptyPage, parsePage, searchFromQuery, PAGE_SIZE, type PageResult } from '@/utils/pagination.ts';

const router = useRouter()
const route = useRoute()

interface Post {
  postId: number
  title: string
  content: string
  authorName: string
  createdAt: string
  viewCnt?: number
  likes?: number
  type: string
  commentCnt?: number
  writerEmail?: string
  regDt?: string
  nickName?: string
}


const pageData = ref<PageResult<Post>>(emptyPage<Post>())
const posts = computed(() => pageData.value.content)

// 게시판 테이블용 데이터 (번호 / 제목 [댓글수] / 등록자 / 등록일)
const boardRows = computed<BoardRow[]>(() => posts.value.map((p) => ({
  id: p.postId,
  title: p.title,
  writer: p.nickName || p.writerEmail,
  regDt: p.regDt,
  commentCnt: p.commentCnt,
})))
const loading = ref(false)


const getPosts = () => {

  loading.value = true
  apiClient.get('/post', {
    params: apiParamsFromQuery(route.query) // { title, writer, startDate, endDate, page(0부터), size }
  })
    .then((response) => {
    // 결과가 없으면 서버가 204(body 없음)로 응답 → parsePage 가 빈 페이지로 처리
    pageData.value = parsePage<Post>(response.data)
  })
  .catch(error => {
    console.error('Error fetching posts:', error)
    alert('질문 목록을 불러오는 데 실패했습니다.')
  })
  .finally(() => {
    loading.value = false
  })
}

const goToDetail = (postId: number) => {
  router.push({ name: 'postDetail', params: { postId } })
}


// ---------- 검색 / 페이지 (URL 쿼리가 기준) ----------
// 검색 조건과 페이지 번호를 URL(?page=2&title=..)에 담아두므로
// 새로고침, 뒤로가기, 링크 공유 시에도 같은 목록이 보임
const searchInitial = computed(() => searchFromQuery(route.query));
const isSearching = () => Object.keys(searchInitial.value).length > 0;

const onSearch = (params: ListSearchParams) => {
  const query = { ...params }; // 새 검색은 항상 1페이지부터 (page 생략 = 1페이지)
  if (JSON.stringify(query) === JSON.stringify(route.query)) {
    getPosts(); // URL 이 같으면 watch 가 동작하지 않으므로 직접 다시 조회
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
  if (route.name === listRouteName) getPosts();
}, { immediate: true });
</script>

<template>
  <div class="posts-container">
    <div class="posts-header">
      <h1>묻고답하기</h1>
      <!-- 비로그인 상태로 누르면 라우터 가드가 알림 후 로그인 창을 띄움 -->
      <router-link :to="{ name: 'postCreate' }" class="write-btn btn" id="writeBtn">
        <i class="fas fa-pen"></i>
        질문하기
      </router-link>
    </div>
    <div class="posts-search">
      <ListSearchBar :initial="searchInitial" @search="onSearch" />
    </div>

    <div class="posts-board">
      <BoardTable
          :rows="boardRows"
          :page="pageData.page"
          :size="PAGE_SIZE"
          :total-elements="pageData.totalElements"
          :loading="loading"
          :empty-text="isSearching() ? '검색 결과가 없습니다.' : '아직 등록된 질문이 없습니다.'"
          @select="goToDetail"
      />
    </div>

    <ListPagination
        :page="pageData.page"
        :total-pages="pageData.totalPages"
        :total-elements="pageData.totalElements"
        @change="onPageChange"
    />
  </div>
</template>

<style scoped>
.posts-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 1.5rem;
}

.posts-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 2rem;
  padding: 0 0.5rem;
}

.posts-header h1 {
  font-size: 2rem;
  font-weight: bold;
  color: white;
}

.posts-search {
  padding: 0 0.5rem;
}

.posts-board {
  padding: 0 0.5rem;
}

.write-btn {
  background-color: #2563eb;
  color: white;
  padding: 0.75rem 1.5rem;
  border: none;
  border-radius: 0.375rem;
  font-weight: 500;
  cursor: pointer;
  text-decoration: none;
  display: inline-flex;
  align-items: center;
  gap: 0.5rem;
  transition: background-color 0.2s;
}

.write-btn:hover {
  background-color: #1d4ed8;
}

@media (max-width: 768px) {
  .posts-container {
    padding: 0 1rem;
  }

  .posts-header {
    flex-direction: column;
    gap: 1rem;
    align-items: stretch;
  }

  .posts-header h1 {
    text-align: center;
  }

  .write-btn {
    align-self: center;
  }
}
</style>