<script setup lang="ts">
/**
 * 목록 페이지네이션 (공지사항 / 게시물 공용)
 *
 *   ‹  1  …  4  [5]  6  …  12  ›
 *
 * - page 는 0부터 시작하는 인덱스, 화면에는 1부터 표시
 * - 현재 페이지 주변 번호만 보여주고 나머지는 … 로 생략
 */
import { computed } from 'vue';

const props = withDefaults(defineProps<{
  page: number;          // 현재 페이지 (0부터)
  totalPages: number;
  totalElements?: number;
  siblings?: number;     // 현재 페이지 양옆에 보여줄 번호 개수
}>(), {
  siblings: 1,
});

const emit = defineEmits<{
  (e: 'change', page: number): void;
}>();

type Item = { type: 'page'; index: number } | { type: 'ellipsis'; key: string };

const items = computed<Item[]>(() => {
  const total = props.totalPages;
  const current = props.page;
  const s = props.siblings;
  if (total <= 0) return [];

  // 생략 없이 모두 보여줘도 되는 개수: 처음 + 끝 + 현재 + 양옆 + … 2칸
  const maxPlain = s * 2 + 5;
  if (total <= maxPlain) {
    return Array.from({ length: total }, (_, i) => ({ type: 'page', index: i }) as Item);
  }

  const left = Math.max(current - s, 1);
  const right = Math.min(current + s, total - 2);
  const result: Item[] = [{ type: 'page', index: 0 }];

  // 앞쪽: 1 바로 다음이면 번호, 멀면 …
  if (left > 2) result.push({ type: 'ellipsis', key: 'left' });
  else if (left === 2) result.push({ type: 'page', index: 1 });

  for (let i = left; i <= right; i++) result.push({ type: 'page', index: i });

  if (right < total - 3) result.push({ type: 'ellipsis', key: 'right' });
  else if (right === total - 3) result.push({ type: 'page', index: total - 2 });

  result.push({ type: 'page', index: total - 1 });
  return result;
});

const go = (index: number) => {
  if (index < 0 || index >= props.totalPages || index === props.page) return;
  emit('change', index);
};
</script>

<template>
  <nav v-if="totalPages > 0" class="pagination" aria-label="페이지 이동">
    <p v-if="totalElements !== undefined" class="pagination-summary">
      총 <strong>{{ totalElements.toLocaleString() }}</strong>건 · {{ page + 1 }} / {{ totalPages }} 페이지
    </p>

    <ul v-if="totalPages > 1" class="pagination-list">
      <li>
        <button type="button" class="page-btn nav" :disabled="page === 0" @click="go(page - 1)" aria-label="이전 페이지">
          <i class="fas fa-chevron-left"></i>
        </button>
      </li>

      <li v-for="item in items" :key="item.type === 'page' ? item.index : item.key">
        <span v-if="item.type === 'ellipsis'" class="page-ellipsis">…</span>
        <button
            v-else
            type="button"
            class="page-btn"
            :class="{ active: item.index === page }"
            :aria-current="item.index === page ? 'page' : undefined"
            @click="go(item.index)"
        >
          {{ item.index + 1 }}
        </button>
      </li>

      <li>
        <button type="button" class="page-btn nav" :disabled="page >= totalPages - 1" @click="go(page + 1)" aria-label="다음 페이지">
          <i class="fas fa-chevron-right"></i>
        </button>
      </li>
    </ul>
  </nav>
</template>

<style scoped>
.pagination {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.75rem;
  margin: 2rem 0 1rem;
}

.pagination-summary {
  font-size: 0.85rem;
  color: #9ca3af;
  margin: 0;
}

.pagination-summary strong {
  color: #f9fafb;
  font-weight: 600;
}

.pagination-list {
  display: flex;
  align-items: center;
  gap: 0.375rem;
  list-style: none;
  padding: 0.375rem;
  margin: 0;
  background-color: #1f2937;
  border: 1px solid #374151;
  border-radius: 9999px;
}

.page-btn {
  min-width: 2.25rem;
  height: 2.25rem;
  padding: 0 0.6rem;
  border: none;
  border-radius: 9999px;
  background: transparent;
  color: #d1d5db;
  font-size: 0.9rem;
  font-weight: 500;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  transition: background-color 0.15s, color 0.15s, transform 0.1s;
}

.page-btn:hover:not(:disabled):not(.active) {
  background-color: #374151;
  color: #ffffff;
}

.page-btn:active:not(:disabled) {
  transform: scale(0.94);
}

.page-btn:focus-visible {
  outline: 2px solid #60a5fa;
  outline-offset: 2px;
}

.page-btn.active {
  background-color: #3b82f6;
  color: #ffffff;
  cursor: default;
  box-shadow: 0 2px 8px rgba(59, 130, 246, 0.35);
}

.page-btn:disabled {
  color: #4b5563;
  cursor: not-allowed;
}

.page-btn.nav {
  font-size: 0.8rem;
}

.page-ellipsis {
  min-width: 1.5rem;
  text-align: center;
  color: #6b7280;
  user-select: none;
}

@media (max-width: 480px) {
  .page-btn {
    min-width: 2rem;
    height: 2rem;
    font-size: 0.85rem;
  }
}
</style>
