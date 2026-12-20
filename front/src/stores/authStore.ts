import { defineStore } from 'pinia'

interface AuthState {
    accessToken: string | null
    refreshToken: string | null
    member: LoginMember | null
}


type Role = 'USER' | 'ADMIN'

interface LoginMember {
    id: number
    loginId: string
    name: string
    nickName: string
    memType: string
    role: Role
    joinDt: string
    phoneNo: string
    addr: string
    addrDtl: string
}

// localStorage 에는 JSON 문자열로 저장되어 있으므로 객체로 복원 (깨진 값이면 null)
const loadMember = (): LoginMember | null => {
    const raw = localStorage.getItem('member')
    if (!raw) return null
    try {
        return JSON.parse(raw) as LoginMember
    } catch {
        return null
    }
}

export const useAuthStore = defineStore('auth', {
    state: (): AuthState => ({
        accessToken: localStorage.getItem('accessToken'),
        refreshToken: localStorage.getItem('refreshToken'),
        member: loadMember()
    }),

    getters: {
        isLoggedIn: (state) => !!state.accessToken,
        // 화면 표시용 권한 체크. 실제 권한 검증은 서버(SecurityConfig hasRole("ADMIN"))에서 한다.
        isAdmin: (state) => !!state.accessToken && state.member?.role === 'ADMIN',
        getMember: (state) => {
            if (state.member) {
                return {
                    memId: state.member.id,
                    name: state.member.name,
                    nickName: state.member.nickName,
                    email: state.member.loginId,
                    phoneNo: state.member.phoneNo,
                    address: state.member.addr,
                    addressDetail: state.member.addrDtl,
                }
            }
            return null
        },

    },
    actions: {
        // member: 로그인 응답은 JSON 문자열, 토큰 재발급(jwtStore) 시에는 이미 객체로 넘어온다
        login(accessToken: string, refreshToken: string, member: LoginMember | string | null) {
            const parsed: LoginMember | null =
                typeof member === 'string' ? JSON.parse(member) : member
            this.accessToken = accessToken
            this.refreshToken = refreshToken
            this.member = parsed
            localStorage.setItem('accessToken', accessToken)
            localStorage.setItem('refreshToken', refreshToken)
            if (parsed) {
                localStorage.setItem('member', JSON.stringify(parsed))
            } else {
                localStorage.removeItem('member')
            }
        },

        // 설정 화면에서 내 정보를 수정한 뒤 화면(헤더 닉네임 등)에 바로 반영
        updateMember(member: LoginMember) {
            this.member = member
            localStorage.setItem('member', JSON.stringify(member))
        },

        logout() {
            this.accessToken = null
            this.refreshToken = null
            this.member = null
            localStorage.removeItem('accessToken')
            localStorage.removeItem('refreshToken')
            localStorage.removeItem('member')
        },
    },
})
