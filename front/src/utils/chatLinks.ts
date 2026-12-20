/**
 * 챗봇 답변을 안전하게 화면에 표시하기 위한 변환
 * - v-html 을 쓰지 않고 [텍스트, 링크] 조각으로 나눠서 렌더링 → AI 가 HTML/스크립트를 내도 그대로 글자로 보임
 * - 마크다운 링크 [이름](경로) 중 허용된 것만 링크로: 사이트 내부 경로, GitHub, mailto
 */
export type ChatSegment =
  | { type: 'text'; text: string }
  | { type: 'internal'; text: string; to: string }
  | { type: 'external'; text: string; href: string };

const LINK = /\[([^\]\n]{1,80})\]\(([^)\s]{1,300})\)/g;
const INTERNAL_PREFIXES = ['/about', '/projects', '/notice', '/post'];
const EXTERNAL_PREFIXES = ['https://github.com/limhunmuk', 'mailto:'];

function isInternal(href: string): boolean {
  if (href === '/') return true;
  if (!href.startsWith('/') || href.startsWith('//')) return false;
  return INTERNAL_PREFIXES.some((p) => href === p || href.startsWith(p + '/') || href.startsWith(p + '?') || href.startsWith(p + '#'));
}

const EMAIL = /[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}/g;

/**
 * @param contactEmail 있으면 답변 속 메일 주소를 모두 이 주소로 바꿈
 *                     (사이트에 공개된 메일은 하나뿐인데, 작은 모델이 주소를 틀리게 쓰는 경우가 있어서)
 */
export function toSegments(content: string, contactEmail?: string): ChatSegment[] {
  let text = content.replace(/\*\*/g, ''); // 굵게 표시(**)는 기호만 제거
  if (contactEmail) text = text.replace(EMAIL, contactEmail);
  const out: ChatSegment[] = [];
  let last = 0;
  for (const m of text.matchAll(LINK)) {
    const [whole, label, href] = m;
    const idx = m.index ?? 0;
    if (idx > last) out.push({ type: 'text', text: text.slice(last, idx) });
    if (isInternal(href)) out.push({ type: 'internal', text: label, to: href });
    else if (EXTERNAL_PREFIXES.some((p) => href.startsWith(p))) out.push({ type: 'external', text: label, href });
    else out.push({ type: 'text', text: label });
    last = idx + whole.length;
  }
  if (last < text.length) out.push({ type: 'text', text: text.slice(last) });
  return out;
}
