<script setup lang="ts">
/**
 * 목록 검색바 (공지사항 / 게시물 공용)
 * - 기간(등록일 시작~종료), 작성자, 제목 검색
 * - 검색 시 비어 있지 않은 조건만 담아서 'search' 이벤트로 전달
 *   → 부모에서 axios params 로 그대로 넘기면 됨 (GET /api/xxx?title=..&writer=..&startDate=..&endDate=..)
 */
import { ref, watch } from 'vue';

export interface ListSearchParams {
  title?: string;
  writer?: string;
  startDate?: string; // yyyy-MM-dd
  endDate?: string;   // yyyy-MM-dd
}

const props = defineProps<{
  /** 초기 검색값 (URL 쿼리에서 복원 → 새로고침/뒤로가기 시에도 입력값 유지) */
  initial?: ListSearchParams;
}>();

const emit = defineEmits<{
  (e: 'search', params: ListSearchParams): void;
}>();

const startDate = ref('');
const endDate = ref('');
const writer = ref('');
const title = ref('');

// 뒤로가기 등으로 URL 의 검색 조건이 바뀌면 입력칸도 맞춰줌
watch(() => props.initial, (v) => {
  startDate.value = v?.startDate ?? '';
  endDate.value = v?.endDate ?? '';
  writer.value = v?.writer ?? '';
  title.value = v?.title ?? '';
}, { immediate: true, deep: true });

const search = () => {
  if (startDate.value && endDate.value && startDate.value > endDate.value) {
    alert('시작일이 종료일보다 늦을 수 없습니다.');
    return;
  }

  const params: ListSearchParams = {};
  if (startDate.value) params.startDate = startDate.value;
  if (endDate.value) params.endDate = endDate.value;
  if (writer.value.trim()) params.writer = writer.value.trim();
  if (title.value.trim()) params.title = title.value.trim();

  emit('search', params);
};

const reset = () => {
  startDate.value = '';
  endDate.value = '';
  writer.value = '';
  title.value = '';
  emit('search', {});
};
</script>

<template>
  <form class="search-bar" @submit.prevent="search">
    <div class="search-field date-range">
      <label>기간</label>
      <div class="date-inputs">
        <input type="date" v-model="startDate" :max="endDate || undefined" aria-label="시작일">
        <span class="tilde">~</span>
        <input type="date" v-model="endDate" :min="startDate || undefined" aria-label="종료일">
      </div>
    </div>

    <div class="search-field">
      <label for="searchWriter">작성자</label>
      <input id="searchWriter" type="text" v-model="writer" placeholder="닉네임 또는 아이디">
    </div>

    <div class="search-field grow">
      <label for="searchTitle">제목</label>
      <input id="searchTitle" type="text" v-model="title" placeholder="제목 검색어">
    </div>

    <div class="search-actions">
      <button type="submit" class="btn btn-primary">
        <i class="fas fa-search"></i>
        검색
      </button>
      <button type="button" class="btn btn-outline" @click="reset">
        초기화
      </button>
    </div>
  </form>
</template>

<style scoped>
.search-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: 0.75rem;
  background-color: #1f2937;
  border: 1px solid #374151;
  border-radius: 0.5rem;
  padding: 1rem;
  margin-bottom: 1.5rem;
}

.search-field {
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
  min-width: 10rem;
}

.search-field.grow {
  flex: 1;
  min-width: 12rem;
}

.search-field label {
  font-size: 0.8rem;
  color: #9ca3af;
}

.search-field input {
  background-color: #111827;
  border: 1px solid #374151;
  border-radius: 0.375rem;
  color: #f9fafb;
  padding: 0.5rem 0.75rem;
  font-size: 0.9rem;
  height: 2.375rem;
  box-sizing: border-box;
}

.search-field input:focus {
  outline: none;
  border-color: #60a5fa;
}

/* 다크 배경에서 달력 아이콘이 보이도록 */
.search-field input[type="date"]::-webkit-calendar-picker-indicator {
  filter: invert(0.8);
  cursor: pointer;
}

.date-inputs {
  display: flex;
  align-items: center;
  gap: 0.4rem;
}

.tilde {
  color: #9ca3af;
}

.search-actions {
  display: flex;
  gap: 0.5rem;
}

.search-actions .btn {
  height: 2.375rem;
  display: inline-flex;
  align-items: center;
  gap: 0.4rem;
  white-space: nowrap;
}

@media (max-width: 640px) {
  .search-field,
  .search-field.grow,
  .date-inputs input {
    min-width: 0;
    width: 100%;
  }
  .search-field.date-range,
  .search-actions {
    width: 100%;
  }
  .search-actions .btn {
    flex: 1;
    justify-content: center;
  }
}
</style>
