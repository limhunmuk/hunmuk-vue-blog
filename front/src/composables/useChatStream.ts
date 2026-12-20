import { useAuthStore } from '@/stores/authStore';

/**
 * POST /api/chat/stream 의 SSE 응답을 fetch 로 읽음
 * (EventSource 는 GET 만 되고, axios 는 브라우저에서 스트리밍을 못 받아서 fetch 사용)
 * 서버 이벤트: 기본 {"t":"조각"} / event: done / event: error {"message"}
 */
export interface StreamHandlers {
  onToken: (text: string) => void;
  onError: (message: string) => void;
  onDone: () => void;
}

async function post(body: unknown, signal: AbortSignal, withAuth: boolean) {
  const headers: Record<string, string> = { 'Content-Type': 'application/json' };
  const token = useAuthStore().accessToken;
  if (withAuth && token) headers.Authorization = `Bearer ${token}`;
  return fetch('/api/chat/stream', { method: 'POST', headers, body: JSON.stringify(body), signal });
}

export async function streamChat(conversationId: string, message: string, signal: AbortSignal, h: StreamHandlers) {
  let res = await post({ conversationId, message }, signal, true);
  // 로그인 토큰이 만료됐으면 비로그인으로 다시 (챗봇은 로그인 없이도 되므로)
  if (res.status === 401) res = await post({ conversationId, message }, signal, false);

  if (!res.ok || !res.body) {
    let msg = '답변을 받지 못했어요. 잠시 후 다시 시도해주세요.';
    try {
      const data = await res.json();
      if (typeof data?.message === 'string') msg = data.message;
    } catch { /* JSON 아님 */ }
    h.onError(msg);
    return;
  }

  const reader = res.body.getReader();
  const decoder = new TextDecoder();
  let buffer = '';
  let finished = false;

  const handleEvent = (raw: string) => {
    let event = 'message';
    const data: string[] = [];
    for (const line of raw.split(/\r?\n/)) {
      if (line.startsWith('event:')) event = line.slice(6).trim();
      else if (line.startsWith('data:')) data.push(line.slice(5).replace(/^ /, ''));
    }
    if (!data.length) return;
    let payload: any;
    try {
      payload = JSON.parse(data.join('\n'));
    } catch {
      return;
    }
    if (event === 'error') {
      finished = true;
      h.onError(payload.message ?? '답변 중 오류가 발생했어요.');
    } else if (event === 'done') {
      finished = true;
      h.onDone();
    } else if (typeof payload.t === 'string') {
      h.onToken(payload.t);
    }
  };

  while (true) {
    const { value, done } = await reader.read();
    if (done) break;
    buffer += decoder.decode(value, { stream: true });
    const parts = buffer.split(/\r?\n\r?\n/);
    buffer = parts.pop() ?? '';
    parts.forEach(handleEvent);
  }
  if (buffer.trim()) handleEvent(buffer);
  if (!finished) h.onDone();
}
