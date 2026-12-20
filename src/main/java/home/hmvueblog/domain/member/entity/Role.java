package home.hmvueblog.domain.member.entity;

/**
 * 회원 권한. DB(member.role)에는 접두사 없이 USER / ADMIN 으로 저장하고,
 * Spring Security 권한으로 변환할 때만 "ROLE_" 접두사를 붙인다.
 */
public enum Role {
    USER,
    ADMIN;

    public String getAuthority() {
        return "ROLE_" + name();
    }
}
