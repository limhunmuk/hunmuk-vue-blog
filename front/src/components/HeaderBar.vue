
<script setup>
import UserInfo from './UserInfo.vue';
import MobileNav from './MobileNav.vue';

const props = defineProps({
  loginYn: {
    type: Boolean,
    default: false
  }
})

//alert(`로그인 여부 > ${props.loginYn}`);
</script>

<template>
  <header class="header">
    <div class="container">
      <div class="header-content">
        <div class="logo">
          <router-link to="/">내 블로그</router-link>
        </div>

        <nav class="nav desktop-nav">
          <router-link to="/" class="nav-link">홈</router-link>
          <router-link to="/about" class="nav-link">소개</router-link>
          <router-link to="/projects" class="nav-link">프로젝트</router-link>
          <router-link to="/notice" class="nav-link">새소식</router-link>
          <router-link to="/post" class="nav-link">묻고답하기</router-link>
        </nav>

        <UserInfo @show-login="$emit('show-login')" @show-register="$emit('show-register')" :loginYn="props.loginYn" />
      </div>
      <MobileNav />

    </div>
  </header>
</template>

<style scoped>
/* styles here */
</style>
