<script setup>
import HeaderBar from './components/HeaderBar.vue';
import LoginModal from './components/LoginModal.vue';
import RegisterModal from './components/RegisterModal.vue';
import ChatbotWidget from './components/chat/ChatbotWidget.vue';
import { useAuthStore } from './stores/authStore'; // authStore를 가져옵니다.
import { useUiStore } from './stores/uiStore';
import { ref } from 'vue';

// 로그인 모달은 전역 store 로 관리 (라우터 가드에서도 열 수 있도록)
const uiStore = useUiStore();
const showRegister = ref(false);
const isAdmin = ref(false);

const openLogin = () => {
  uiStore.openLogin();
};

const isLogin = ref(false); // 로그인 상태를 관리하는 변수
const authStore = useAuthStore();
isLogin.value = authStore.isLoggedIn; // authStore에서 로그인 상태를 가져옵니다.
isAdmin.value = authStore.isAdmin; // authStore에서 로그인 상태를 가져옵니다.

//alert(isLogin.value ? "로그인 상태입니다.1" : "로그인 상태가 아닙니다.2");
</script>
<template>
  <HeaderBar @show-login="openLogin()" @show-register="showRegister = true" :loginYn="isLogin"  />
  <div>
    로그인창 활성화 > showLogin : {{uiStore.loginOpen}}
  </div>
  <div>
    회원가입 창 활성화 > showRegister : {{showRegister}}
  </div>
  <div>
    로그인 여부 > isLogin : {{isLogin}}
  </div>
  <div>
    관리자 여부 > isAdmin : {{isAdmin}}
  </div>

  <main class="main">
    <router-view />
  </main>

  <LoginModal
      v-if="uiStore.loginOpen"
      @closeLoginPop="uiStore.closeLogin()"
      @switchToRegister="uiStore.closeLogin(); showRegister = true" />
  <RegisterModal
      v-if="showRegister"
      @closeJoinPop="showRegister = false"
      @switchToLogin="showRegister = false; uiStore.openLogin()" />

  <!-- 우측 하단 AI 챗봇 (모든 페이지) -->
  <ChatbotWidget />
</template>

