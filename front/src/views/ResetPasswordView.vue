<script setup lang="ts">
/**
 * 새 비밀번호 설정 - 메일 속 링크(/reset-password?token=...)로 들어오는 화면
 *   1. POST /api/auth/password-reset/verify  { token }  → 링크 유효성 확인 (만료/사용됨 안내)
 *   2. POST /api/auth/password-reset/confirm { token, newPassword, confirmPassword }
 * 토큰은 읽은 뒤 주소창에서 지움 (브라우저 기록/공유로 새는 것 방지)
 */
import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import apiClient from '@/stores/jwtStore';
import { errorMessage } from '@/utils/apiError';
import { useUiStore } from '@/stores/uiStore';
import { useAuthStore } from '@/stores/authStore';

const route = useRoute();
const router = useRouter();
const uiStore = useUiStore();
const authStore = useAuthStore();

const token = ref('');
const checking = ref(true);
const invalidMessage = ref('');
const maskedEmail = ref('');

const form = reactive({ newPassword: '', confirmPassword: '' });
const showPw = ref(false);
const saving = ref(false);
const error = ref('');
const done = ref(false);

const tooShort = computed(() => !!form.newPassword && form.newPassword.length < 8);
const mismatch = computed(() => !!form.confirmPassword && form.newPassword !== form.confirmPassword);

onMounted(async () => {
  token.value = typeof route.query.token === 'string' ? route.query.token : '';
  if (token.value) {
    router.replace({ name: 'resetPassword' }); // 주소창에서 토큰 제거
  }
  if (!token.value) {
    invalidMessage.value = '재설정 링크가 올바르지 않습니다. 메일의 링크를 다시 확인해주세요.';
    checking.value = false;
    return;
  }
  try {
    const { data } = await apiClient.post('/auth/password-reset/verify', { token: token.value });
    maskedEmail.value = data.email;
  } catch (e) {
    invalidMessage.value = errorMessage(e, '재설정 링크가 만료되었거나 이미 사용되었습니다.');
  } finally {
    checking.value = false;
  }
});

const submit = async () => {
  error.value = '';
  if (tooShort.value || !form.newPassword) {
    error.value = '새 비밀번호는 8자 이상 입력해주세요.';
    return;
  }
  if (form.newPassword !== form.confirmPassword) {
    error.value = '새 비밀번호와 확인 값이 일치하지 않습니다.';
    return;
  }
  saving.value = true;
  try {
    await apiClient.post('/auth/password-reset/confirm', { token: token.value, ...form });
    done.value = true;
    form.newPassword = '';
    form.confirmPassword = '';
    if (authStore.isLoggedIn) {
      authStore.logout(); // 다른 계정으로 로그인돼 있던 경우 등 → 새 비밀번호로 다시 로그인
    }
  } catch (e) {
    error.value = errorMessage(e, '비밀번호 변경에 실패했습니다.');
  } finally {
    saving.value = false;
  }
};

const goLogin = () => {
  router.push({ name: 'home' });
  uiStore.openLogin();
};
</script>

<template>
  <div class="container auth-page">
    <div class="auth-card">
      <h1><i class="fas fa-lock"></i> 새 비밀번호 설정</h1>

      <p v-if="checking" class="desc">링크를 확인하는 중...</p>

      <template v-else-if="invalidMessage">
        <p class="error">{{ invalidMessage }}</p>
        <router-link :to="{ name: 'forgotPassword' }" class="btn btn-primary btn-full">비밀번호 찾기 다시 하기</router-link>
      </template>

      <template v-else-if="done">
        <div class="done">
          <i class="fas fa-check-circle"></i>
          <p>비밀번호가 변경되었습니다. 새 비밀번호로 로그인해주세요.</p>
        </div>
        <button class="btn btn-primary btn-full" @click="goLogin">로그인하기</button>
      </template>

      <form v-else @submit.prevent="submit">
        <p class="desc"><strong>{{ maskedEmail }}</strong> 계정의 새 비밀번호를 입력해주세요.</p>
        <div class="field">
          <label for="newPassword">새 비밀번호</label>
          <input id="newPassword" v-model="form.newPassword" :type="showPw ? 'text' : 'password'"
                 autocomplete="new-password" :class="{ invalid: tooShort }">
          <small :class="{ warn: tooShort }">8자 이상 64자 이하</small>
        </div>
        <div class="field">
          <label for="confirmPassword">새 비밀번호 확인</label>
          <input id="confirmPassword" v-model="form.confirmPassword" :type="showPw ? 'text' : 'password'"
                 autocomplete="new-password" :class="{ invalid: mismatch }">
          <small v-if="mismatch" class="warn">비밀번호가 일치하지 않습니다.</small>
        </div>
        <label class="check">
          <input v-model="showPw" type="checkbox"> 비밀번호 표시
        </label>
        <p v-if="error" class="error">{{ error }}</p>
        <button type="submit" class="btn btn-primary btn-full" :disabled="saving">
          {{ saving ? '변경 중...' : '비밀번호 변경' }}
        </button>
      </form>
    </div>
  </div>
</template>

<style scoped src="./auth-page.css"></style>
