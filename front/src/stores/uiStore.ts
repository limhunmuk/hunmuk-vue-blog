import { defineStore } from 'pinia'

/**
 * 화면 공통 상태 (로그인 모달)
 *
 * 로그인이 필요한 페이지에 비로그인으로 들어가면 router 가 openLogin(가려던 경로)를 호출하고,
 * LoginModal 은 로그인 성공 후 redirectAfterLogin 으로 이동시킨다.
 */
export const useUiStore = defineStore('ui', {
    state: () => ({
        loginOpen: false,
        redirectAfterLogin: null as string | null,
    }),
    actions: {
        openLogin(redirect: string | null = null) {
            this.redirectAfterLogin = redirect
            this.loginOpen = true
        },
        closeLogin() {
            this.loginOpen = false
        },
        /** 로그인 후 이동할 경로를 꺼내고 비움 */
        takeRedirect(): string | null {
            const path = this.redirectAfterLogin
            this.redirectAfterLogin = null
            return path
        },
    },
})
