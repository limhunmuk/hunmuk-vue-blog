<script setup lang="ts">
/**
 * 비밀번호 찾기 - 이메일 입력 → 재설정 링크 메일 발송
 *   POST /api/auth/password-reset/request { email }
 * 가입 여부와 관계없이 서버는 같은 안내를 돌려준다 (가입된 이메일을 알아낼 수 없게).
 */
import { ref } from 'vue';
import apiClient from '@/stores/jwtStore';
import { errorMessage } from '@/utils/apiError';
import { useUiStore } from '@/stores/uiStore';

const uiStore = useUiStore();

const email = ref('');
const sending = ref(false);
const sentMessage = ref('');
const devToken = ref('');   // 개발용: 메일 발송이 꺼져 있을 때 서버가 내려주는 재설정 링크의 토큰
const error = ref('');

const submit = async () => {
  error.value = '';
  if (!email.value.trim()) {
    error.value = '이메일을 입력해주세요.';
    return;
  }
  sending.value = true;
  try {
    const { data } = await apiClient.post('/auth/password-reset/request', { email: email.value.trim() });
    sentMessage.value = data.message;
    devToken.value = data.devLink ? new URL(data.devLink).searchParams.get('token') ?? '' : '';
  } catch (e) {
    error.value = errorMessage(e, '요청에 실패했습니다. 잠시 후 다시 시도해주세요.');
  } finally {
    sending.value = false;
  }
};
</script>

<template>
  <div class="container auth-page">
    <div class="auth-card">
      <h1><i class="fas fa-key"></i> 비밀번호 찾기</h1>

      <template v-if="!sentMessage">
        <p class="desc">가입한 이메일을 입력하면 비밀번호를 재설정할 수 있는 링크를 보내드립니다.</p>
        <form @submit.prevent="submit">
          <div class="field">
            <label for="resetEmail">이메일</label>
            <input id="resetEmail" v-model="email" type="email" autocomplete="email" placeholder="example@email.com" required>
          </div>
          <p v-if="error" class="error">{{ error }}</p>
          <button type="submit" class="btn btn-primary btn-full" :disabled="sending">
            {{ sending ? '보내는 중...' : '재설정 링크 받기' }}
          </button>
        </form>
      </template>

      <template v-else>
        <div class="done">
          <i class="fas fa-envelope-open-text"></i>
          <p>{{ sentMessage }}</p>
          <p class="hint">링크는 30분 동안 한 번만 사용할 수 있습니다.</p>
        </div>
        <button class="btn btn-outline btn-full" :disabled="sending" @click="submit">
          메일이 안 왔나요? 다시 보내기
        </button>
        <!-- 개발용: 메일 발송이 꺼져 있을 때만 서버가 링크를 내려줌 -->
        <p v-if="devToken" class="dev-link">
          <span class="dev-badge">개발용</span>
          메일 발송이 꺼져 있어 링크를 바로 보여드립니다.
          <router-link :to="{ name: 'resetPassword', query: { token: devToken } }">비밀번호 재설정 화면으로 이동 →</router-link>
        </p>
      </template>

      <p class="footer-link">
        비밀번호가 생각났나요? <a href="#" @click.prevent="uiStore.openLogin()">로그인</a>
      </p>
    </div>
  </div>
</template>

<style scoped src="./auth-page.css"></style>
