
<script setup>
import { ref } from 'vue';
import {useRoute, useRouter} from "vue-router";
import axiosRequest from "@/stores/jwtStore.ts";
import {useAuthStore} from "@/stores/authStore.js";
import { useUiStore } from "@/stores/uiStore";
const authStore = useAuthStore();
const uiStore = useUiStore();
const router = useRouter();
let routeInfo = useRoute();

const email = ref('limhunmuk@gmail.com');
const password = ref('1234');
const showPassword = ref(false);
const errorMsg = ref('');   // error 대신 이 이름으로 통일
const loading = ref(false);

const emit = defineEmits(['closeLoginPop', 'switchToRegister']);

const closeModal = () => {
  emit('closeLoginPop', false);
};

const togglePassword = () => {
  showPassword.value = !showPassword.value;
};

const handleLogin = () => {

  errorMsg.value = '';
  if (email.value === '') {
    errorMsg.value = '이메일을 입력해주세요.';
  }else if(password.value === '') {
    errorMsg.value = '비밀번호를 입력해주세요.';
  } else {
    loading.value = true;
    axiosRequest.post('/login', {
      loginId: email.value,
      password: password.value
    })
    .then(response => {

      console.log("========로그인 응답 ========== :");
      console.log(response);
      console.log("========로그인 응답 ========== :");

      if (response.status === 200) {
        authStore.login(response.data.accessToken, response.data.refreshToken, response.data.member);
        closeModal();
        // 로그인이 필요한 페이지에서 열린 경우 → 원래 가려던 페이지로 이동
        const redirect = uiStore.takeRedirect();
        if (redirect) {
          router.push(redirect);
        }
      } else {
        errorMsg.value = response.data.message || '로그인 실패';
      }
    })
    .catch(() => {
      errorMsg.value = '이메일 또는 비밀번호가 올바르지 않습니다.';
    })
    .finally(() => {
      loading.value = false;
    });
  }
};

const socialLogin = (provider) => {
  alert(`${provider}로 로그인 시도`);
};

// 비밀번호 찾기 화면으로 이동
const goToForgotPassword = () => {
  closeModal();
  router.push({ name: 'forgotPassword' });
};

// 회원가입 모달로 전환 (모달 표시 여부는 App.vue 가 v-if 로 관리하므로 이벤트로 알린다)
const goToRegister = () => {
  emit('switchToRegister');
};
</script>

<template>
  <div class="modal" id="loginModal" v-show="true" :class="{ 'show': true }">
    <div class="modal-content">
      <div class="modal-header">
        <h2>로그인</h2>
        <button class="modal-close" @click="closeModal">X</button>
      </div>
      <form @submit.prevent="handleLogin">
        <div class="form-group">
          <label for="loginEmail">이메일</label>
          <input type="email" id="loginEmail" v-model.trim="email" required>
        </div>
        <div class="form-group">
          <label for="loginPassword">비밀번호</label>
          <div class="password-input">
            <input id="loginPassword" :type="showPassword ? 'text' : 'password'" v-model="password" required>
            <button type="button" class="password-toggle" @click="togglePassword">
              <i :class="showPassword ? 'fas fa-eye-slash' : 'fas fa-eye'"></i>
            </button>
          </div>
        </div>
        <!-- 전역 CSS(.error-message)가 기본 display:none 이라 show 클래스가 있어야 보임 -->
        <div class="error-message" :class="{ show: !!errorMsg }">{{ errorMsg }}</div>
        <div class="forgot-link">
          <a href="#" @click.prevent="goToForgotPassword">비밀번호를 잊으셨나요?</a>
        </div>
        <button type="submit" class="btn btn-primary btn-full" :disabled="loading">
          {{ loading ? '로그인 중...' : '로그인' }}
        </button>
      </form>

      <div class="social-login">
        <div class="divider"><span>또는</span></div>
        <button class="btn btn-social google" @click="socialLogin('google')">
          <i class="fab fa-google"></i>
          Google로 계속하기
        </button>
        <button class="btn btn-social github" @click="socialLogin('github')">
          <i class="fab fa-github"></i>
          GitHub로 계속하기
        </button>
      </div>

      <div class="modal-footer">
        <p>계정이 없으신가요? <a href="#" @click.prevent="goToRegister">회원가입</a></p>
      </div>
    </div>
  </div>
</template>

<style scoped>
/* 기존 스타일 적용 가능 */
.forgot-link {
  margin: -0.25rem 0 1rem;
  text-align: right;
  font-size: 0.85rem;
}

.forgot-link a {
  color: #60a5fa;
}
</style>