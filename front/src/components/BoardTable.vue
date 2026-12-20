<script setup lang="ts">
/**
 * 게시판 목록 테이블 (공지사항 / 게시물 공용)
 *
 *   번호 | 제목                     | 등록자 | 등록일
 *   ─────┼──────────────────────────┼────────┼───────────
 *   중요 | 서버 점검 안내            | 관리자 | 2026-12-13
 *    127 | 첫 글입니다 [3]           | hunmuk | 14:32        ← 오늘 글은 시간만 표시
 *
 * - 본문은 목록에 보여주지 않고, 행을 클릭하면 상세 화면으로 이동 ('select' 이벤트)
 * - 번호는 전체 건수 기준 역순 (최신 글이 가장 큰 번호)
 * - 관리 버튼 등 추가 칸이 필요하면 #actions 슬롯 사용
 * - 모바일에서는 표 대신 "제목 / 등록자 · 등록일" 2줄 카드 형태로 표시
 */
import { useSlots } from 'vue';

export interface BoardRow {
  id: number;
  title: string;
  writer?: string;
  regDt?: string;
  important?: boolean;   // true 면 번호 대신 '중요' 배지 + 강조
  commentCnt?: number;   // 0보다 크면 제목 옆에 [n] 표시
}

const props = defineProps<{
  rows: BoardRow[];
  page: number;           // 현재 페이지 (0부터)
  size: number;           // 페이지당 건수
  totalElements: number;
  loading?: boolean;
  emptyText?: string;
}>();

const emit = defineEmits<{
  (e: 'select', id: number): void;
}>();

const slots = useSlots();

/** 전체 건수 기준 역순 번호: 총 128건, 1페이지 첫 줄 → 128 */
const rowNo = (index: number) => props.totalElements - props.page * props.size - index;

const pad = (n: number) => String(n).padStart(2, '0');

/** 오늘 글은 HH:mm, 그 외는 yyyy-MM-dd */
const formatDate = (value?: string) => {
  if (!value) return '-';
  const d = new Date(value);
  if (isNaN(d.getTime())) return '-';
  const now = new Date();
  const isToday = d.getFullYear() === now.getFullYear()
      && d.getMonth() === now.getMonth()
      && d.getDate() === now.getDate();
  return isToday
      ? `${pad(d.getHours())}:${pad(d.getMinutes())}`
      : `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
};
</script>

<template>
  <div class="board" :class="{ 'is-loading': loading }">
    <table class="board-table">
      <colgroup>
        <col class="col-no">
        <col>
        <col class="col-writer">
        <col class="col-date">
        <col v-if="slots.actions" class="col-actions">
      </colgroup>
      <thead>
        <tr>
          <th scope="col">번호</th>
          <th scope="col">제목</th>
          <th scope="col">등록자</th>
          <th scope="col">등록일</th>
          <th v-if="slots.actions" scope="col">관리</th>
        </tr>
      </thead>
      <tbody>
        <tr v-if="!loading && rows.length === 0" class="empty-row">
          <td :colspan="slots.actions ? 5 : 4">{{ emptyText ?? '게시글이 없습니다.' }}</td>
        </tr>

        <tr
            v-for="(row, index) in rows"
            :key="row.id"
            class="board-row"
            :class="{ important: row.important }"
            tabindex="0"
            @click="emit('select', row.id)"
            @keydown.enter="emit('select', row.id)"
        >
          <td class="cell-no">
            <span v-if="row.important" class="badge-important">중요</span>
            <template v-else>{{ rowNo(index) }}</template>
          </td>
          <td class="cell-title">
            <span v-if="row.important" class="badge-important mobile-only">중요</span>
            <span class="title-text">{{ row.title }}</span>
            <span v-if="row.commentCnt && row.commentCnt > 0" class="comment-cnt">[{{ row.commentCnt }}]</span>
          </td>
          <td class="cell-writer">{{ row.writer || '-' }}</td>
          <td class="cell-date">{{ formatDate(row.regDt) }}</td>
          <td v-if="slots.actions" class="cell-actions" @click.stop>
            <slot name="actions" :row="row" />
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>

<style scoped>
.board {
  transition: opacity 0.15s;
}

.board.is-loading {
  opacity: 0.5;
  pointer-events: none;
}

.board-table {
  width: 100%;
  border-collapse: collapse;
  table-layout: fixed;
  font-size: 0.95rem;
}

.col-no { width: 5rem; }
.col-writer { width: 9rem; }
.col-date { width: 7.5rem; }
.col-actions { width: 5.5rem; }

thead th {
  padding: 0.85rem 0.75rem;
  font-size: 0.8rem;
  font-weight: 600;
  letter-spacing: 0.02em;
  color: #9ca3af;
  text-align: center;
  border-top: 2px solid #4b5563;
  border-bottom: 1px solid #374151;
  background-color: rgba(31, 41, 55, 0.6);
}

thead th:nth-child(2) {
  text-align: left;
}

tbody td {
  padding: 0.95rem 0.75rem;
  border-bottom: 1px solid #1f2937;
  color: #d1d5db;
  text-align: center;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.board-row {
  cursor: pointer;
  transition: background-color 0.15s;
}

.board-row:hover,
.board-row:focus-visible {
  background-color: #1f2937;
  outline: none;
}

.board-row:hover .title-text,
.board-row:focus-visible .title-text {
  color: #60a5fa;
}

.board-row.important {
  background-color: rgba(220, 38, 38, 0.06);
}

.board-row.important:hover {
  background-color: rgba(220, 38, 38, 0.12);
}

.board-row.important .title-text {
  font-weight: 600;
  color: #f3f4f6;
}

.cell-no {
  color: #6b7280;
  font-size: 0.85rem;
  font-variant-numeric: tabular-nums;
}

.cell-title {
  text-align: left !important;
}

.title-text {
  color: #f9fafb;
  transition: color 0.15s;
}

.comment-cnt {
  margin-left: 0.4rem;
  color: #60a5fa;
  font-size: 0.85rem;
  font-weight: 600;
}

.cell-writer {
  color: #9ca3af;
  font-size: 0.9rem;
}

.cell-date {
  color: #6b7280;
  font-size: 0.85rem;
  font-variant-numeric: tabular-nums;
}

.cell-actions {
  cursor: default;
}

.badge-important {
  display: inline-block;
  padding: 0.15rem 0.5rem;
  border-radius: 9999px;
  background-color: rgba(220, 38, 38, 0.2);
  color: #f87171;
  font-size: 0.75rem;
  font-weight: 600;
}

.mobile-only {
  display: none;
}

.empty-row td {
  padding: 3.5rem 1rem;
  color: #9ca3af;
  cursor: default;
}

/* ---------- 모바일: 2줄 카드 형태 ---------- */
@media (max-width: 640px) {
  .board-table,
  .board-table tbody,
  .board-table tr,
  .board-table td {
    display: block;
    width: 100%;
  }

  .board-table colgroup,
  .board-table thead,
  .cell-no {
    display: none !important;
  }

  .board-table tbody {
    border-top: 2px solid #4b5563;
  }

  .board-row {
    display: grid !important;
    grid-template-columns: auto auto 1fr auto;
    align-items: center;
    column-gap: 0.5rem;
    row-gap: 0.35rem;
    padding: 0.9rem 0.25rem;
    border-bottom: 1px solid #1f2937;
  }

  .board-row td {
    padding: 0;
    border: none;
    text-align: left;
  }

  .cell-title {
    grid-column: 1 / -1;
    white-space: normal !important;
    display: -webkit-box !important;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
  }

  .cell-writer,
  .cell-date {
    width: auto !important;
    font-size: 0.8rem;
  }

  .cell-writer::after {
    content: '·';
    margin-left: 0.5rem;
    color: #4b5563;
  }

  .cell-actions {
    grid-column: 4;
    width: auto !important;
    justify-self: end;
  }

  .mobile-only {
    display: inline-block;
    margin-right: 0.4rem;
  }

  .empty-row td {
    text-align: center;
  }
}
</style>
