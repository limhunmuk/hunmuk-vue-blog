package home.hmvueblog.web.util;

import home.hmvueblog.web.config.exception.ForbiddenException;
import home.hmvueblog.web.config.exception.UnauthorizedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/**
 * 현재 로그인 사용자 정보 (JwtAuthorizationFilter 가 SecurityContext 에 넣어둔 값)
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    /** 로그인 ID (비로그인이면 empty) */
    public static Optional<String> loginId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        return Optional.ofNullable(auth.getName());
    }

    /** 로그인 ID (비로그인이면 401) */
    public static String requireLoginId() {
        return loginId().orElseThrow(() -> new UnauthorizedException("로그인이 필요합니다."));
    }

    /** 관리자 여부 */
    public static boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    /**
     * 작성자 본인 또는 관리자인지 확인 (아니면 403)
     * @param ownerLoginId 글의 작성자 로그인 ID (regId)
     */
    public static void checkOwnerOrAdmin(String ownerLoginId) {
        String me = requireLoginId();
        if (!me.equals(ownerLoginId) && !isAdmin()) {
            throw new ForbiddenException("본인이 작성한 글만 수정/삭제할 수 있습니다.");
        }
    }
}
