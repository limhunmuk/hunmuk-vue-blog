/**
 * API 오류에서 사용자에게 보여줄 메시지 추출
 * 서버(GlobalExceptionHandler)는 { message: "..." } 형태로 응답한다.
 */
export function errorMessage(error: any, fallback: string): string {
  const status = error?.response?.status;
  const message = error?.response?.data?.message;
  if (typeof message === 'string' && message.trim()) return message;
  if (status === 401) return '로그인이 필요합니다. 다시 로그인해주세요.';
  if (status === 403) return '권한이 없습니다.';
  if (status === 404) return '요청한 대상을 찾을 수 없습니다.';
  return fallback;
}
