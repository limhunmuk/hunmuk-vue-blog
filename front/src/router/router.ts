import { createRouter, createWebHistory } from 'vue-router'
import HomeView from "@/views/HomeView.vue";
import NoticeListView from "@/views/NoticeListView.vue";
import NoticeDetailView from "@/views/NoticeDetailView.vue"
import NoticeCreateView from "@/views/NoticeCreateView.vue";
import NoticeEditView from "@/views/NoticeEditView.vue";
import PostListView from "@/views/PostListView.vue";
import PostDetailView from "@/views/PostDetailView.vue";
import PostFormView from "@/views/PostFormView.vue";
import ProfileView from "@/views/ProfileView.vue";
import SettingsView from "@/views/SettingsView.vue";
import ForgotPasswordView from "@/views/ForgotPasswordView.vue";
import AboutView from "@/views/AboutView.vue";
import ProjectsView from "@/views/ProjectsView.vue";
import ResetPasswordView from "@/views/ResetPasswordView.vue";
import { useAuthStore } from "@/stores/authStore";
import { useUiStore } from "@/stores/uiStore";

/*
 * meta.requiresAuth  : 로그인 필요 (비로그인 → 알림 후 로그인 창, 로그인하면 원래 가려던 화면으로 이동)
 * meta.requiresAdmin : 관리자만 (일반 회원 → 알림 후 이동 취소)
 * ※ 화면 접근 제어일 뿐이고, 실제 권한 검증은 서버(SecurityConfig, 서비스)에서 한다.
 */
declare module 'vue-router' {
  interface RouteMeta {
    requiresAuth?: boolean
    requiresAdmin?: boolean
  }
}

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'home',
      component: HomeView,
    },
    {
      path: '/notice',
      name: 'notice',
      component: NoticeListView
    },
    {
      path: '/notice/new',
      name: 'noticeCreate',
      component: NoticeCreateView,
      meta: { requiresAuth: true, requiresAdmin: true },
    },
    {
      path: '/notice/:noticeId',
      name: 'noticeDetail',
      component: NoticeDetailView,
      props: true
    },
    {
      path: '/notice/:noticeId/edit',
      name: 'noticeEdit',
      component: NoticeEditView,
      props: true,
      meta: { requiresAuth: true, requiresAdmin: true },
    },
    {
      path: '/post',
      name: 'post',
      component: PostListView
    },
    {
      path: '/post/new',
      name: 'postCreate',
      component: PostFormView,
      meta: { requiresAuth: true },
    },
    {
      path: '/post/:postId',
      name: 'postDetail',
      component: PostDetailView,
      props: true
    },
    {
      path: '/post/:postId/edit',
      name: 'postEdit',
      component: PostFormView,
      props: true,
      meta: { requiresAuth: true },
    },
    {
      path: '/profile',
      name: 'profile',
      component: ProfileView,
      meta: { requiresAuth: true },
    },
    {
      path: '/settings',
      name: 'settings',
      component: SettingsView,
      meta: { requiresAuth: true },
    },
    {
      // 포트폴리오: 소개 (경력 타임라인, 기술 스택, 자격증)
      path: '/about',
      name: 'about',
      component: AboutView,
    },
    {
      // 포트폴리오: 프로젝트 전체 (?skill=&role=&company= 필터)
      path: '/projects',
      name: 'projects',
      component: ProjectsView,
    },
    {
      // 비밀번호 찾기 (이메일로 재설정 링크 받기)
      path: '/forgot-password',
      name: 'forgotPassword',
      component: ForgotPasswordView,
    },
    {
      // 메일 속 링크로 들어오는 새 비밀번호 설정 화면 (?token=...)
      path: '/reset-password',
      name: 'resetPassword',
      component: ResetPasswordView,
    },
  ],
})

router.beforeEach((to, from) => {
  const authStore = useAuthStore()
  const uiStore = useUiStore()

  // 주소창 직접 입력/새로고침처럼 이전 화면이 없으면 홈으로, 있으면 현재 화면에 머무름
  const stayOrHome = from.matched.length === 0 ? { name: 'home' } : false

  if (to.meta.requiresAuth && !authStore.isLoggedIn) {
    alert('로그인이 필요한 페이지입니다.\n로그인 후 이용해주세요.')
    uiStore.openLogin(to.fullPath) // 로그인 성공 시 이 경로로 이동
    return stayOrHome
  }

  if (to.meta.requiresAdmin && !authStore.isAdmin) {
    alert('관리자만 이용할 수 있는 페이지입니다.')
    return stayOrHome
  }

  return true
})

export default router
