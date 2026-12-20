package home.hmvueblog.web.config;

import org.springframework.data.domain.AuditorAware;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * JPA Auditing 의 "현재 사용자" 제공자
 *
 * @EnableJpaAuditing(HmVueBlogApplication) 이 이 빈을 자동으로 사용해서
 * 엔티티 저장 시 @CreatedBy(regId), 수정 시 @LastModifiedBy(modId) 에
 * 로그인한 사용자의 로그인 ID 를 자동으로 채운다.
 *
 * - 로그인 사용자: JwtAuthorizationFilter 가 SecurityContext 에 넣어둔 loginId
 * - 비로그인(회원가입 등): Optional.empty() → 엔티티에 직접 넣은 값을 그대로 유지
 */
@Component
public class LoginUserAuditorAware implements AuditorAware<String> {

    @Override
    public Optional<String> getCurrentAuditor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        return Optional.ofNullable(auth.getName());
    }
}
