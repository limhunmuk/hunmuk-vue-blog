/**
 * 목록 페이지네이션 공용 유틸
 *
 * - 서버(Spring Data Page) 응답을 화면에서 쓰기 쉬운 형태로 변환
 * - URL 쿼리(?page=2&title=..) <-> API 파라미터 변환
 *
 * 페이지 번호 규칙
 *   URL / 화면 : 1부터 시작 (?page=1 이 첫 페이지)
 *   API(서버)  : 0부터 시작 (page=0 이 첫 페이지)
 */
import type { LocationQuery } from 'vue-router';
import type { ListSearchParams } from '@/components/ListSearchBar.vue';

export const PAGE_SIZE = 10;

export interface PageResult<T> {
  content: T[];
  page: number;          // 0부터 시작
  totalPages: number;
  totalElements: number;
}

export const emptyPage = <T>(): PageResult<T> => ({ content: [], page: 0, totalPages: 0, totalElements: 0 });

/**
 * Spring Page 응답 파싱
 * - 기본(PageImpl 직렬화): { content, number, totalPages, totalElements, ... }
 * - PagedModel(VIA_DTO) : { content, page: { number, totalPages, totalElements, size } }
 * - 204 No Content 등 body 가 비어 있으면 빈 페이지
 */
export function parsePage<T>(data: any): PageResult<T> {
  if (!data || typeof data !== 'object') return emptyPage<T>();
  const meta = data.page && typeof data.page === 'object' ? data.page : data;
  return {
    content: Array.isArray(data.content) ? data.content : [],
    page: Number(meta.number ?? 0),
    totalPages: Number(meta.totalPages ?? 0),
    totalElements: Number(meta.totalElements ?? 0),
  };
}

const str = (v: unknown) => (typeof v === 'string' && v.trim() ? v.trim() : undefined);

/** URL 쿼리에서 검색 조건만 꺼냄 (검색바 초기값용) */
export function searchFromQuery(query: LocationQuery): ListSearchParams {
  const params: ListSearchParams = {};
  const title = str(query.title), writer = str(query.writer);
  const startDate = str(query.startDate), endDate = str(query.endDate);
  if (title) params.title = title;
  if (writer) params.writer = writer;
  if (startDate) params.startDate = startDate;
  if (endDate) params.endDate = endDate;
  return params;
}

/** URL 쿼리의 페이지 번호(1부터) → 0부터 시작하는 페이지 인덱스 */
export function pageFromQuery(query: LocationQuery): number {
  const n = parseInt(String(query.page ?? '1'), 10);
  return Number.isFinite(n) && n > 1 ? n - 1 : 0;
}

/** URL 쿼리 → API 요청 파라미터 */
export function apiParamsFromQuery(query: LocationQuery) {
  return { ...searchFromQuery(query), page: pageFromQuery(query), size: PAGE_SIZE };
}
