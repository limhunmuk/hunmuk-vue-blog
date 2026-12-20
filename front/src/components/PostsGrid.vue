<script setup lang="ts">
/** 홈: 최근 질문 (묻고답하기 최신 5개) */
import { onMounted, ref } from 'vue';
import apiClient from '@/stores/jwtStore';
import { parsePage } from '@/utils/pagination';

interface RecentPost {
  postId: number;
  title: string;
  nickName?: string;
  writerEmail?: string;
  regDt?: string;
  commentCnt?: number;
}

const posts = ref<RecentPost[]>([]);
const loading = ref(true);
const failed = ref(false);

onMounted(async () => {
  try {
    const res = await apiClient.get('/post', { params: { page: 0, size: 5 } });
    posts.value = parsePage<RecentPost>(res.data).content;
  } catch {
    failed.value = true;
  } finally {
    loading.value = false;
  }
});

const formatDate = (v?: string) => {
  if (!v) return '';
  const d = new Date(v);
  return isNaN(d.getTime()) ? '' : `${d.getMonth() + 1}.${d.getDate()}`;
};
</script>

<template>
  <section class="posts-section">
    <div class="head">
      <h2>최근 질문</h2>
      <router-link :to="{ name: 'post' }" class="more">묻고답하기 →</router-link>
    </div>

    <p v-if="loading" class="empty">불러오는 중...</p>
    <p v-else-if="failed" class="empty">목록을 불러오지 못했습니다.</p>
    <p v-else-if="!posts.length" class="empty">아직 등록된 질문이 없습니다.</p>

    <ul v-else class="recent-list">
      <li v-for="p in posts" :key="p.postId">
        <router-link :to="{ name: 'postDetail', params: { postId: p.postId } }">
          <span class="title">{{ p.title }}</span>
          <span v-if="p.commentCnt" class="comments">[{{ p.commentCnt }}]</span>
          <span class="meta">{{ p.nickName || p.writerEmail }} · {{ formatDate(p.regDt) }}</span>
        </router-link>
      </li>
    </ul>
  </section>
</template>

<style scoped>
.posts-section {
  margin: 2rem 0;
}

.head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 0.75rem;
  padding-bottom: 0.5rem;
  border-bottom: 1px solid #374151;
}

.head h2 {
  margin: 0;
  font-size: 1.4rem;
  font-weight: 600;
}

.more {
  font-size: 0.85rem;
  color: #60a5fa;
  text-decoration: none;
}

.empty {
  color: #6b7280;
  font-size: 0.9rem;
}

.recent-list {
  margin: 0;
  padding: 0;
  list-style: none;
}

.recent-list a {
  display: flex;
  align-items: baseline;
  gap: 0.5rem;
  padding: 0.65rem 0.25rem;
  color: inherit;
  text-decoration: none;
  border-bottom: 1px solid #1f2937;
}

.recent-list a:hover .title {
  color: #60a5fa;
}

.title {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.comments {
  font-size: 0.8rem;
  color: #60a5fa;
}

.meta {
  margin-left: auto;
  flex-shrink: 0;
  font-size: 0.78rem;
  color: #6b7280;
}
</style>
