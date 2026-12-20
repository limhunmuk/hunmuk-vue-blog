<script setup lang="ts">
/**
 * AI 챗봇 - 평소엔 하단 전체 "AI 문의하기" 바, 접으면 우측 하단 플로팅 버튼 (Spring AI + Ollama/Claude, 서버 설정 AI_PROVIDER 로 선택)
 * - 사이트/프로젝트 안내, 관련 페이지 링크, 문의하기(메일)
 * - 대화 ID(UUID)는 localStorage 에 보관 → 로그인 없이도 새로고침 후 이전 대화 이어보기
 */
import { computed, nextTick, onBeforeUnmount, ref, watch, watchEffect } from 'vue';
import { useRouter } from 'vue-router';
import { streamChat } from '@/composables/useChatStream';
import { toSegments } from '@/utils/chatLinks';

interface ChatItem {
  role: 'user' | 'assistant';
  content: string;
  error?: boolean;
}

const STORAGE_KEY = 'chat.conversationId';
const CONTACT_EMAIL = 'ihm2119@naver.com';
const GREETING = '안녕하세요! 임훈묵 님의 포트폴리오 안내 챗봇이에요.\n경력, 프로젝트, 기술 스택이나 이 사이트에 대해 물어보세요.';
const QUICK_QUESTIONS = [
  '어떤 프로젝트를 했나요?',
  '주력 기술 스택은?',
  'Vue.js 경험이 있나요?',
  '이 사이트는 어떻게 만들었나요?',
];

const router = useRouter();

const open = ref(false);
const mode = ref<'chat' | 'contact'>('chat');
const messages = ref<ChatItem[]>([]);
const input = ref('');
const streaming = ref(false);
const historyLoaded = ref(false);
const bodyEl = ref<HTMLElement | null>(null);
const inputEl = ref<HTMLTextAreaElement | null>(null);
let controller: AbortController | null = null;

const conversationId = ref(loadConversationId());

// 닫혀 있을 때 모양: 'bar' = 하단 전체 강조 바(기본), 'fab' = 우측 하단 작은 버튼(접은 상태)
const LAYOUT_KEY = 'chat.layout';
const BAR_HEIGHT = 'var(--chat-bar-h, 4.5rem)';
const layout = ref<'bar' | 'fab'>(localStorage.getItem(LAYOUT_KEY) === 'fab' ? 'fab' : 'bar');
watch(layout, (v) => localStorage.setItem(LAYOUT_KEY, v));

// 하단 바가 페이지 마지막 내용을 가리지 않도록 body 아래 여백 확보
const showBar = computed(() => !open.value && layout.value === 'bar');
watchEffect(() => {
  document.body.style.paddingBottom = showBar.value ? BAR_HEIGHT : '';
});
// 가운데 패널이 열려 있으면 뒤 페이지 스크롤 잠금 + Esc 로 닫기
watchEffect(() => {
  document.body.style.overflow = open.value ? 'hidden' : '';
});
function onEsc(e: KeyboardEvent) {
  if (e.key === 'Escape' && open.value) open.value = false;
}
window.addEventListener('keydown', onEsc);
onBeforeUnmount(() => {
  document.body.style.paddingBottom = '';
  document.body.style.overflow = '';
  window.removeEventListener('keydown', onEsc);
});

async function openAndAsk(question?: string) {
  open.value = true;
  mode.value = 'chat';
  await loadHistory();
  if (question) send(question);
}

// 지금 서버가 쓰는 모델 (Ollama / Claude) - 헤더 표시용
const providerLabel = ref('AI');
fetch('/api/chat/info')
    .then((r) => (r.ok ? r.json() : null))
    .then((d) => { if (d?.provider) providerLabel.value = String(d.provider).replace('(로컬 LLM)', ''); })
    .catch(() => {});

function newId(): string {
  if (typeof crypto !== 'undefined' && 'randomUUID' in crypto) return crypto.randomUUID();
  // 구형 브라우저용
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0;
    return (c === 'x' ? r : (r & 0x3) | 0x8).toString(16);
  });
}

function loadConversationId(): string {
  const saved = localStorage.getItem(STORAGE_KEY);
  if (saved && /^[0-9a-f-]{36}$/i.test(saved)) return saved;
  const id = newId();
  localStorage.setItem(STORAGE_KEY, id);
  return id;
}

const showQuick = computed(() => !streaming.value && !messages.value.some((m) => m.role === 'user'));

async function scrollToBottom() {
  await nextTick();
  if (bodyEl.value) bodyEl.value.scrollTop = bodyEl.value.scrollHeight;
}

async function loadHistory() {
  if (historyLoaded.value) return;
  historyLoaded.value = true;
  try {
    const res = await fetch(`/api/chat/history?conversationId=${encodeURIComponent(conversationId.value)}`);
    if (!res.ok) return;
    const items: { role: string; content: string }[] = await res.json();
    if (items.length && !messages.value.length) {
      messages.value = items.map((i) => ({ role: i.role === 'user' ? 'user' : 'assistant', content: i.content }));
    }
  } catch {
    /* 기록 없이 시작 */
  }
}

// 입력창에 바로 커서 (모바일은 키보드가 화면을 덮으므로 제외)
async function focusInput() {
  if (window.innerWidth <= 640) return;
  await nextTick();
  inputEl.value?.focus();
}

watch(open, async (v) => {
  if (v) {
    focusInput();
    await loadHistory();
    scrollToBottom();
  }
});

// 문의하기 → 대화로 돌아올 때, 답변이 끝나 입력창이 다시 활성화될 때도 포커스
watch(mode, (m) => { if (m === 'chat' && open.value) focusInput(); });
watch(streaming, (v) => { if (!v && open.value && mode.value === 'chat') focusInput(); });

async function send(text?: string) {
  const question = (text ?? input.value).trim();
  if (!question || streaming.value) return;
  if (question.length > 500) {
    messages.value.push({ role: 'assistant', content: '질문은 500자 이내로 입력해주세요.', error: true });
    return;
  }
  input.value = '';
  messages.value.push({ role: 'user', content: question });
  messages.value.push({ role: 'assistant', content: '' });
  const answer = messages.value[messages.value.length - 1];
  streaming.value = true;
  controller = new AbortController();
  scrollToBottom();

  try {
    await streamChat(conversationId.value, question, controller.signal, {
      onToken: (t) => {
        answer.content += t;
        scrollToBottom();
      },
      onError: (msg) => {
        answer.content = answer.content ? `${answer.content}\n\n(${msg})` : msg;
        answer.error = true;
      },
      onDone: () => {},
    });
  } catch (e: any) {
    if (e?.name !== 'AbortError') {
      answer.content = answer.content || '서버에 연결하지 못했어요. 잠시 후 다시 시도해주세요.';
      answer.error = true;
    }
  } finally {
    if (!answer.content) answer.content = '(답변을 멈췄어요)';
    streaming.value = false;
    controller = null;
    scrollToBottom();
  }
}

function stop() {
  controller?.abort();
}

function newConversation() {
  stop();
  const id = newId();
  localStorage.setItem(STORAGE_KEY, id);
  conversationId.value = id;
  messages.value = [];
  mode.value = 'chat';
}

function onKeydown(e: KeyboardEvent) {
  if (e.key === 'Enter' && !e.shiftKey && !e.isComposing) {
    e.preventDefault();
    send();
  }
}

function go(to: string) {
  router.push(to);
  // 가운데 모달이 페이지를 가리므로 이동하면 닫기
  open.value = false;
}

// ----- 문의하기 -----
const contact = ref({ name: '', email: '', message: '' });
const contactSending = ref(false);
const contactResult = ref<{ ok: boolean; text: string } | null>(null);

function openContact() {
  mode.value = 'contact';
  contactResult.value = null;
  // 최근 질문을 문의 내용 초안으로
  if (!contact.value.message) {
    const lastQuestion = [...messages.value].reverse().find((m) => m.role === 'user');
    if (lastQuestion) contact.value.message = lastQuestion.content;
  }
}

async function sendContact() {
  const c = contact.value;
  if (!c.name.trim() || !c.email.trim() || !c.message.trim()) {
    contactResult.value = { ok: false, text: '이름, 이메일, 문의 내용을 모두 입력해주세요.' };
    return;
  }
  contactSending.value = true;
  contactResult.value = null;
  try {
    const res = await fetch('/api/chat/contact', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ ...c, conversationId: conversationId.value }),
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
      contactResult.value = { ok: false, text: data.message ?? '문의를 보내지 못했어요.' };
    } else if (data.sent) {
      contactResult.value = { ok: true, text: '문의를 보냈어요. 적어주신 이메일로 답장드릴게요.' };
      contact.value = { name: '', email: '', message: '' };
    } else {
      contactResult.value = {
        ok: false,
        text: `지금은 메일 자동 발송이 꺼져 있어요. ${data.contactEmail ?? CONTACT_EMAIL} 로 직접 보내주세요.`,
      };
    }
  } catch {
    contactResult.value = { ok: false, text: `서버에 연결하지 못했어요. ${CONTACT_EMAIL} 로 직접 보내주세요.` };
  } finally {
    contactSending.value = false;
  }
}
</script>

<template>
  <!-- 기본: 하단 전체 강조 바 -->
  <div v-if="showBar" class="chat-bar" role="region" aria-label="AI 문의하기">
    <div class="bar-inner">
      <span class="bar-badge"><span aria-hidden="true">✨</span> AI 문의하기</span>
      <button type="button" class="bar-input" @click="openAndAsk()">
        경력 · 프로젝트 · 기술 스택, AI에게 바로 물어보세요…
        <span class="bar-send" aria-hidden="true">↵</span>
      </button>
      <div class="bar-quick">
        <button v-for="q in QUICK_QUESTIONS.slice(0, 2)" :key="q" type="button" @click="openAndAsk(q)">{{ q }}</button>
        <button type="button" class="quick-contact" @click="open = true; openContact()">✉️ 문의 남기기</button>
      </div>
      <button type="button" class="bar-fold" @click="layout = 'fab'" title="작은 버튼으로 접기" aria-label="AI 문의하기 바 접기">
        접기 <span aria-hidden="true">⌄</span>
      </button>
    </div>
  </div>

  <!-- 접은 상태: 하단 가운데 플로팅 -->
  <div v-else-if="!open" class="fab-wrap">
    <button type="button" class="fab-unfold" @click="layout = 'bar'" title="하단 바로 펼치기" aria-label="AI 문의하기 바 펼치기">⌃</button>
    <button type="button" class="chat-fab" @click="openAndAsk()" aria-label="AI 챗봇 열기">
      <span class="fab-icon" aria-hidden="true">💬</span>
      <span class="fab-text">AI에게 물어보기 <span class="fab-hint">· 경력 · 프로젝트 · 기술 스택</span></span>
      <span class="fab-arrow" aria-hidden="true">↵</span>
    </button>
  </div>

  <template v-else>
  <div class="chat-backdrop" @click="open = false" aria-hidden="true"></div>
  <section class="chat-panel" role="dialog" aria-modal="true" aria-label="AI 챗봇">
    <header class="chat-head">
      <div>
        <strong>AI 챗봇</strong>
        <span class="sub">포트폴리오 안내 · Spring AI + {{ providerLabel }}</span>
      </div>
      <div class="head-actions">
        <button type="button" @click="mode === 'contact' ? (mode = 'chat') : openContact()">
          {{ mode === 'contact' ? '대화로' : '문의하기' }}
        </button>
        <button type="button" @click="newConversation" title="새 대화">새 대화</button>
        <button type="button" class="close" @click="open = false" aria-label="닫기">✕</button>
      </div>
    </header>

    <!-- 대화 -->
    <template v-if="mode === 'chat'">
      <div ref="bodyEl" class="chat-body">
        <div class="msg assistant">
          <p class="bubble">{{ GREETING }}</p>
        </div>

        <div v-for="(m, i) in messages" :key="i" class="msg" :class="[m.role, { error: m.error }]">
          <p class="bubble">
            <template v-if="m.role === 'assistant'">
              <template v-for="(seg, j) in toSegments(m.content, CONTACT_EMAIL)" :key="j">
                <a v-if="seg.type === 'internal'" :href="seg.to" @click.prevent="go(seg.to)">{{ seg.text }}</a>
                <a v-else-if="seg.type === 'external'" :href="seg.href" target="_blank" rel="noopener noreferrer">{{ seg.text }}</a>
                <template v-else>{{ seg.text }}</template>
              </template>
              <span v-if="streaming && i === messages.length - 1" class="cursor" aria-hidden="true">▍</span>
            </template>
            <template v-else>{{ m.content }}</template>
          </p>
          <button v-if="m.error" type="button" class="link-btn" @click="openContact">문의하기로 남기기 →</button>
        </div>

        <div v-if="showQuick" class="quick">
          <button v-for="q in QUICK_QUESTIONS" :key="q" type="button" @click="send(q)">{{ q }}</button>
          <button type="button" class="quick-contact" @click="openContact">✉️ 문의하기</button>
        </div>
      </div>

      <form class="chat-input" @submit.prevent="send()">
        <textarea ref="inputEl" v-model="input" rows="2" maxlength="500" placeholder="궁금한 점을 물어보세요 (Enter 전송, Shift+Enter 줄바꿈)"
                  @keydown="onKeydown" :disabled="streaming"></textarea>
        <button v-if="streaming" type="button" class="send stop" @click="stop">중지</button>
        <button v-else type="submit" class="send" :disabled="!input.trim()">전송</button>
      </form>
      <p class="notice">AI 답변은 틀릴 수 있어요. 대화 내용은 서비스 개선을 위해 저장됩니다.</p>
    </template>

    <!-- 문의하기 -->
    <form v-else class="contact" @submit.prevent="sendContact">
      <p class="contact-desc">
        남겨주신 내용은 <strong>{{ CONTACT_EMAIL }}</strong> 로 전달돼요. 답장은 적어주신 이메일로 드립니다.
      </p>
      <label>이름 / 회사<input v-model="contact.name" maxlength="50" placeholder="홍길동 (OO회사 채용담당)" /></label>
      <label>답장 받을 이메일<input v-model="contact.email" type="email" maxlength="100" placeholder="you@example.com" /></label>
      <label>문의 내용<textarea v-model="contact.message" rows="6" maxlength="2000" placeholder="채용 제안, 프로젝트 문의 등"></textarea></label>
      <p v-if="contactResult" class="result" :class="{ ok: contactResult.ok }">{{ contactResult.text }}</p>
      <div class="contact-actions">
        <a :href="`mailto:${CONTACT_EMAIL}`" class="link-btn">메일 앱으로 보내기</a>
        <button type="submit" class="send" :disabled="contactSending">{{ contactSending ? '보내는 중…' : '보내기' }}</button>
      </div>
    </form>
  </section>
  </template>
</template>

<style scoped>
/* ----- 하단 전체 강조 바 ----- */
.chat-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 900;
  min-height: var(--chat-bar-h, 4.5rem);
  display: flex;
  align-items: center;
  padding: 0.65rem 1.25rem;
  background: linear-gradient(90deg, #1e3a8a, #2563eb 55%, #7c3aed);
  box-shadow: 0 -8px 28px rgba(37, 99, 235, 0.35);
  animation: bar-in 0.35s ease-out;
}

@keyframes bar-in {
  from {
    transform: translateY(100%);
  }
  to {
    transform: translateY(0);
  }
}

.bar-inner {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
}

.bar-badge {
  flex-shrink: 0;
  font-size: 0.95rem;
  font-weight: 700;
  color: #fff;
  white-space: nowrap;
}

.bar-input {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.5rem;
  padding: 0.7rem 1rem;
  font-size: 0.9rem;
  color: #4b5563;
  text-align: left;
  background: #fff;
  border: none;
  border-radius: 999px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.15);
  cursor: text;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.bar-input:hover {
  box-shadow: 0 0 0 3px rgba(255, 255, 255, 0.45);
}

.bar-send {
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 1.8rem;
  height: 1.8rem;
  font-weight: 700;
  color: #fff;
  background: #2563eb;
  border-radius: 50%;
}

.bar-quick {
  display: flex;
  flex-shrink: 0;
  gap: 0.4rem;
}

.bar-quick button {
  padding: 0.45rem 0.75rem;
  font-size: 0.78rem;
  color: #fff;
  white-space: nowrap;
  background: rgba(255, 255, 255, 0.12);
  border: 1px solid rgba(255, 255, 255, 0.45);
  border-radius: 999px;
  cursor: pointer;
}

.bar-quick button:hover {
  background: rgba(255, 255, 255, 0.25);
}

.bar-fold {
  flex-shrink: 0;
  padding: 0.4rem 0.6rem;
  font-size: 0.78rem;
  color: #e0e7ff;
  white-space: nowrap;
  background: transparent;
  border: none;
  cursor: pointer;
}

.bar-fold:hover {
  color: #fff;
  text-decoration: underline;
}

/* ----- 접은 상태(이전 버전) ----- */
.fab-wrap {
  position: fixed;
  left: 50%;
  bottom: 1.25rem;
  z-index: 900;
  display: flex;
  align-items: center;
  gap: 0.5rem;
  width: min(560px, calc(100% - 2rem));
  transform: translateX(-50%);
}

.fab-unfold {
  width: 2rem;
  height: 2rem;
  font-size: 0.9rem;
  color: #bfdbfe;
  background: #111827;
  border: 1px solid #1e40af;
  border-radius: 50%;
  cursor: pointer;
}

.fab-unfold:hover {
  color: #fff;
  background: #1e3a8a;
}

.chat-fab {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 0.5rem;
  padding: 0.85rem 0.9rem 0.85rem 1.2rem;
  font-size: 0.95rem;
  text-align: left;
  font-weight: 600;
  color: #fff;
  background: linear-gradient(135deg, #2563eb, #3b82f6);
  border: none;
  border-radius: 999px;
  box-shadow: 0 8px 24px rgba(37, 99, 235, 0.4);
  cursor: pointer;
}

.fab-text {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.fab-hint {
  font-weight: 400;
  color: #dbeafe;
}

.fab-arrow {
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 1.8rem;
  height: 1.8rem;
  color: #2563eb;
  font-weight: 700;
  background: #fff;
  border-radius: 50%;
}

.chat-fab:hover {
  filter: brightness(1.1);
}

.chat-backdrop {
  position: fixed;
  inset: 0;
  z-index: 900;
  background: rgba(3, 7, 18, 0.6);
  backdrop-filter: blur(3px);
  animation: fade-in 0.2s ease-out;
}

@keyframes fade-in {
  from {
    opacity: 0;
  }
}

.chat-panel {
  position: fixed;
  left: 50%;
  top: 50%;
  z-index: 901;
  display: flex;
  flex-direction: column;
  width: min(820px, calc(100% - 2rem));
  height: min(760px, calc(100vh - 4rem));
  transform: translate(-50%, -50%);
  animation: panel-in 0.25s ease-out;
  color: #e5e7eb;
  background-color: #0b1220;
  border: 1px solid #1f2937;
  border-radius: 1rem;
  box-shadow: 0 16px 48px rgba(0, 0, 0, 0.5);
  overflow: hidden;
}

@keyframes panel-in {
  from {
    opacity: 0;
    transform: translate(-50%, -46%);
  }
}

.chat-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.5rem;
  padding: 1rem 1.25rem;
  background-color: #111827;
  border-bottom: 1px solid #1f2937;
}

.chat-head strong {
  display: block;
  font-size: 1.05rem;
}

.chat-head .sub {
  font-size: 0.7rem;
  color: #9ca3af;
}

.head-actions {
  display: flex;
  gap: 0.25rem;
}

.head-actions button {
  padding: 0.3rem 0.5rem;
  font-size: 0.72rem;
  color: #d1d5db;
  background: #1f2937;
  border: none;
  border-radius: 0.375rem;
  cursor: pointer;
}

.head-actions button:hover {
  background: #374151;
}

.chat-body {
  flex: 1;
  padding: 1.25rem 1.5rem;
  overflow-y: auto;
}

.msg {
  display: flex;
  flex-direction: column;
  margin-bottom: 0.6rem;
}

.msg.user {
  align-items: flex-end;
}

.bubble {
  max-width: 80%;
  margin: 0;
  padding: 0.7rem 0.95rem;
  font-size: 0.95rem;
  line-height: 1.55;
  white-space: pre-wrap;
  word-break: break-word;
  border-radius: 0.75rem;
}

.assistant .bubble {
  background-color: #1f2937;
  border-top-left-radius: 0.25rem;
}

.user .bubble {
  color: #fff;
  background-color: #2563eb;
  border-top-right-radius: 0.25rem;
}

.error .bubble {
  color: #fecaca;
  background-color: #3f1d1d;
}

.bubble a {
  color: #93c5fd;
  text-decoration: underline;
}

.cursor {
  animation: blink 1s steps(1) infinite;
}

@keyframes blink {
  50% {
    opacity: 0;
  }
}

.quick {
  display: flex;
  flex-wrap: wrap;
  gap: 0.4rem;
  margin-top: 0.25rem;
}

.quick button {
  padding: 0.4rem 0.65rem;
  font-size: 0.78rem;
  color: #bfdbfe;
  background: transparent;
  border: 1px solid #1e40af;
  border-radius: 999px;
  cursor: pointer;
}

.quick button:hover {
  background: #1e3a8a;
}

.quick .quick-contact {
  color: #fde68a;
  border-color: #92400e;
}

.chat-input {
  display: flex;
  gap: 0.5rem;
  padding: 0.8rem 1.25rem 0.3rem;
  border-top: 1px solid #1f2937;
}

.chat-input textarea {
  flex: 1;
  resize: none;
  padding: 0.65rem 0.8rem;
  font: inherit;
  font-size: 0.95rem;
  color: #f3f4f6;
  background: #111827;
  border: 1px solid #374151;
  border-radius: 0.5rem;
}

.send {
  align-self: stretch;
  padding: 0 0.9rem;
  font-size: 0.85rem;
  font-weight: 600;
  color: #fff;
  background: #2563eb;
  border: none;
  border-radius: 0.5rem;
  cursor: pointer;
}

.send:disabled {
  opacity: 0.5;
  cursor: default;
}

.send.stop {
  background: #b91c1c;
}

.notice {
  margin: 0;
  padding: 0.3rem 1.25rem 0.75rem;
  font-size: 0.68rem;
  color: #6b7280;
}

.link-btn {
  align-self: flex-start;
  margin-top: 0.3rem;
  padding: 0;
  font-size: 0.75rem;
  color: #93c5fd;
  background: none;
  border: none;
  cursor: pointer;
  text-decoration: underline;
}

.contact {
  display: flex;
  flex-direction: column;
  gap: 0.7rem;
  flex: 1;
  padding: 1.25rem 1.5rem;
  overflow-y: auto;
}

.contact-desc {
  margin: 0;
  font-size: 0.8rem;
  color: #9ca3af;
}

.contact label {
  display: flex;
  flex-direction: column;
  gap: 0.3rem;
  font-size: 0.78rem;
  color: #d1d5db;
}

.contact input,
.contact textarea {
  padding: 0.5rem 0.6rem;
  font: inherit;
  font-size: 0.85rem;
  color: #f3f4f6;
  background: #111827;
  border: 1px solid #374151;
  border-radius: 0.5rem;
  resize: vertical;
}

.result {
  margin: 0;
  font-size: 0.8rem;
  color: #fca5a5;
}

.result.ok {
  color: #6ee7b7;
}

.contact-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.contact-actions .send {
  padding: 0.55rem 1.1rem;
}

@media (max-width: 640px) {
  .chat-panel {
    width: 100%;
    height: 100%;
    border: none;
    border-radius: 0;
  }

  .fab-wrap {
    bottom: 1rem;
  }

  .fab-hint {
    display: none;
  }

  .chat-bar {
    padding: 0.55rem 0.75rem;
  }

  .bar-inner {
    gap: 0.5rem;
  }

  .bar-badge,
  .bar-quick {
    display: none;
  }

  .bar-input {
    font-size: 0.85rem;
  }
}

@media (min-width: 641px) and (max-width: 1024px) {
  .bar-quick button:not(.quick-contact) {
    display: none;
  }
}
</style>
