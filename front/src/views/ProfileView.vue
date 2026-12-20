<script setup lang="ts">
/**
 * 내 프로필 (로그인 필요 - 라우터 가드)
 *  - 왼쪽: 프로필 카드 (닉네임, 아이디, 권한, 가입일, 활동 통계)
 *  - 오른쪽: 내가 쓴 게시물 목록 (게시판 테이블 + 페이지네이션)
 */
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import apiClient from '@/stores/jwtStore.ts';
import BoardTable, { type BoardRow } from '@/components/BoardTable.vue';
import ListPagination from '@/components/ListPagination.vue';
import { emptyPage, parsePage, PAGE_SIZE, type PageResult } from '@/utils/pagination.ts';
import { errorMessage } from '@/utils/apiError.ts';

interface MyProfile {
  id: number;
  loginId: string;
  name: string;
  nickName: string;
  role: 'USER' | 'ADMIN';
  joinDt?: string;
  regDt?: string;
  phoneNo?: string;
  addr?: string;
  addrDtl?: string;
  postCount: number;
  totalViewCnt: number;
}

interface MyPost {
  postId: number;
  title: string;
  writerEmail?: string;
  regDt: string;
  nickName?: string;
  commentCnt?: number;
}

const router = useRouter();

const profile = ref<MyProfile | null>(null);
const profileLoading = ref(true);

const postsPage = ref<PageResult<MyPost>>(emptyPage<MyPost>());
const postsLoading = ref(false);

const displayName = computed(() => profile.value?.nickName || profile.value?.name || profile.value?.loginId || '');
const initial = computed(() => displayName.value.trim().charAt(0).toUpperCase() || '?');

const joinedAt = computed(() => {
  const value = profile.value?.joinDt || profile.value?.regDt;
  if (!value) return '-';
  const d = new Date(value);
  return isNaN(d.getTime()) ? '-' : `${d.getFullYear()}년 ${d.getMonth() + 1}월 ${d.getDate()}일`;
});

const postRows = computed<BoardRow[]>(() => postsPage.value.content.map((p) => ({
  id: p.postId,
  title: p.title,
  writer: p.nickName || p.writerEmail,
  regDt: p.regDt,
  commentCnt: p.commentCnt,
})));

const fetchProfile = async () => {
  profileLoading.value = true;
  try {
    const { data } = await apiClient.get('/me');
    profile.value = data;
  } catch (error) {
    alert(errorMessage(error, '프로필을 불러오지 못했습니다.'));
  } finally {
    profileLoading.value = false;
  }
};

const fetchMyPosts = async (page = 0) => {
  postsLoading.value = true;
  try {
    const { data } = await apiClient.get('/me/posts', { params: { page, size: PAGE_SIZE } });
    postsPage.value = parsePage<MyPost>(data); // 글이 없으면 204 → 빈 페이지
  } catch (error) {
    alert(errorMessage(error, '내 질문을 불러오지 못했습니다.'));
  } finally {
    postsLoading.value = false;
  }
};

onMounted(() => {
  fetchProfile();
  fetchMyPosts();
});

const goToPost = (postId: number) => {
  router.push({ name: 'postDetail', params: { postId } });
};
</script>

<template>
  <div class="container">
    <div class="page-header">
      <h1>내 프로필</h1>
      <router-link :to="{ name: 'settings' }" class="btn btn-outline">
        <i class="fas fa-cog"></i>
        설정
      </router-link>
    </div>

    <div class="profile-layout">
      <!-- 프로필 카드 -->
      <aside class="card profile-summary" :class="{ 'is-loading': profileLoading }">
        <div class="avatar" aria-hidden="true">{{ initial }}</div>
        <h2 class="name">{{ displayName || ' ' }}</h2>
        <p class="login-id">{{ profile?.loginId }}</p>
        <span v-if="profile?.role === 'ADMIN'" class="role-badge admin">관리자</span>
        <span v-else-if="profile" class="role-badge">회원</span>

        <dl class="info">
          <div>
            <dt>가입일</dt>
            <dd>{{ joinedAt }}</dd>
          </div>
          <div v-if="profile?.name">
            <dt>이름</dt>
            <dd>{{ profile.name }}</dd>
          </div>
        </dl>

        <div class="stats">
          <div class="stat">
            <strong>{{ (profile?.postCount ?? 0).toLocaleString() }}</strong>
            <span>질문</span>
          </div>
          <div class="stat">
            <strong>{{ (profile?.totalViewCnt ?? 0).toLocaleString() }}</strong>
            <span>받은 조회수</span>
          </div>
        </div>

        <router-link :to="{ name: 'postCreate' }" class="btn btn-primary btn-block">
          <i class="fas fa-pen"></i>
          새 글 쓰기
        </router-link>
      </aside>

      <!-- 내 게시물 -->
      <section class="card my-posts">
        <div class="section-header">
          <h2>내 질문</h2>
          <span class="count">{{ postsPage.totalElements.toLocaleString() }}건</span>
        </div>

        <BoardTable
            :rows="postRows"
            :page="postsPage.page"
            :size="PAGE_SIZE"
            :total-elements="postsPage.totalElements"
            :loading="postsLoading"
            empty-text="아직 작성한 질문이 없습니다."
            @select="goToPost"
        />

        <ListPagination
            :page="postsPage.page"
            :total-pages="postsPage.totalPages"
            @change="fetchMyPosts"
        />
      </section>
    </div>
  </div>
</template>

<style scoped>
.profile-layout {
  display: grid;
  grid-template-columns: 18rem 1fr;
  gap: 1.5rem;
  align-items: start;
}

.card {
  background-color: #1f2937;
  border: 1px solid #374151;
  border-radius: 0.75rem;
  padding: 1.5rem;
}

.is-loading {
  opacity: 0.5;
}

/* ---------- 프로필 카드 ---------- */
.profile-summary {
  text-align: center;
  position: sticky;
  top: 1.5rem;
}

.avatar {
  width: 5.5rem;
  height: 5.5rem;
  margin: 0.5rem auto 1rem;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 2.25rem;
  font-weight: 700;
  color: #fff;
  background: linear-gradient(135deg, #3b82f6, #8b5cf6);
  box-shadow: 0 8px 24px rgba(59, 130, 246, 0.3);
}

.name {
  font-size: 1.4rem;
  font-weight: 700;
  color: #f9fafb;
  margin: 0;
  word-break: break-all;
}

.login-id {
  margin: 0.25rem 0 0.75rem;
  font-size: 0.875rem;
  color: #9ca3af;
  word-break: break-all;
}

.role-badge {
  display: inline-block;
  padding: 0.2rem 0.65rem;
  border-radius: 9999px;
  font-size: 0.75rem;
  font-weight: 600;
  background-color: rgba(156, 163, 175, 0.15);
  color: #d1d5db;
}

.role-badge.admin {
  background-color: rgba(220, 38, 38, 0.2);
  color: #f87171;
}

.info {
  margin: 1.25rem 0 0;
  text-align: left;
  font-size: 0.875rem;
}

.info > div {
  display: flex;
  justify-content: space-between;
  padding: 0.5rem 0;
  border-top: 1px solid #374151;
}

.info dt {
  color: #9ca3af;
}

.info dd {
  margin: 0;
  color: #e5e7eb;
}

.stats {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.75rem;
  margin: 1rem 0 1.25rem;
}

.stat {
  display: flex;
  flex-direction: column;
  gap: 0.2rem;
  padding: 0.85rem 0.5rem;
  border-radius: 0.5rem;
  background-color: #111827;
}

.stat strong {
  font-size: 1.35rem;
  color: #f9fafb;
  font-variant-numeric: tabular-nums;
}

.stat span {
  font-size: 0.75rem;
  color: #9ca3af;
}

.btn-block {
  width: 100%;
  justify-content: center;
  display: inline-flex;
  align-items: center;
  gap: 0.4rem;
}

/* ---------- 내 게시물 ---------- */
.section-header {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 1rem;
}

.section-header h2 {
  font-size: 1.2rem;
  font-weight: 600;
  margin: 0;
}

.count {
  font-size: 0.85rem;
  color: #9ca3af;
}

@media (max-width: 900px) {
  .profile-layout {
    grid-template-columns: 1fr;
  }
  .profile-summary {
    position: static;
  }
}
</style>
