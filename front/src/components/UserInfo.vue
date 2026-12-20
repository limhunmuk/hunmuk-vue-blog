
<script setup>
/* styles here */
const props = defineProps({
  loginYn: {
    type: Boolean,
    default: false
  }
})

import  {useAuthStore} from "@/stores/authStore.js";
import { useRoute, useRouter } from "vue-router";
const authStore = useAuthStore();
const route = useRoute();
const router = useRouter();

// 로그아웃 후 로그인이 필요한 화면(글쓰기, 프로필, 설정 등)에 있었다면 홈으로 이동
const logout = () => {
  authStore.logout();
  if (route.meta.requiresAuth) {
    router.push({ name: 'home' });
  }
};

</script>

<template>

  <div class="user-info">
    <div class="auth-buttons" v-if="authStore.isLoggedIn === false">
      <button class="btn btn-outline" @click="$emit('show-login')">로그인</button>
      <button class="btn btn-primary" @click="$emit('show-register')">회원가입</button>
    </div>
    <div class="user-details" v-if="authStore.isLoggedIn === true">
      <span class="username">{{ authStore.getMember?.nickName !== '' ? authStore.getMember?.nickName : authStore.getMember?.name }}</span>
      <!-- 프로필/설정은 방문자용 메인 메뉴가 아니라 로그인 사용자 메뉴에 둔다 -->
      <router-link :to="{ name: 'profile' }" class="btn btn-ghost" title="프로필"><i class="fas fa-user"></i></router-link>
      <router-link :to="{ name: 'settings' }" class="btn btn-ghost" title="설정"><i class="fas fa-cog"></i></router-link>
      <button class="btn btn-ghost" @click="logout">로그아웃</button>
    </div>
    <div>
      [{{ props.loginYn}}]
      {{ props.loginYn === true ? '로그인 상태' : '비로그인 상태' }}
    </div>
  </div>

</template>
