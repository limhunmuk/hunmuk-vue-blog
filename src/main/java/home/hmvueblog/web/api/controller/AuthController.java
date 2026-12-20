package home.hmvueblog.web.api.controller;

import home.hmvueblog.domain.member.MemberRepository;
import home.hmvueblog.domain.member.entity.Member;
import home.hmvueblog.domain.member.entity.Role;
import home.hmvueblog.web.util.JwtTokenUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Optional;

/**
 * 토큰 재발급 API
 *
 * 프론트(jwtStore.ts)에서 401 응답을 받으면
 *   POST /api/auth/refresh  { "token": "<refreshToken>" }
 * 로 호출하고, 응답의 accessToken 으로 원래 요청을 재시도한다.
 */
@RestController
@RequiredArgsConstructor
public class AuthController {

    private final JwtTokenUtil jwtTokenUtil;
    private final MemberRepository memberRepository;

    @PostMapping("/api/auth/refresh")
    public ResponseEntity<?> refresh(@RequestBody Map<String, String> body) {

        String refreshToken = body.get("token");

        // 1. 리프레시 토큰 유효성(서명, 만료) 검사
        if (refreshToken == null || refreshToken.isBlank() || !jwtTokenUtil.validateToken(refreshToken)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "리프레시 토큰이 유효하지 않습니다. 다시 로그인해주세요."));
        }

        // 2. 회원이 아직 존재하는지 확인 (탈퇴한 회원은 재발급 불가)
        String loginId = jwtTokenUtil.getToken(refreshToken);
        Optional<Member> member = memberRepository.findByLoginId(loginId);
        if (member.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "존재하지 않는 회원입니다."));
        }

        // 3. 권한은 토큰이 아니라 DB 에서 다시 읽음 → 권한이 바뀌었으면 새 토큰에 바로 반영
        Role role = member.get().getRole() != null ? member.get().getRole() : Role.USER;
        String newAccessToken = jwtTokenUtil.createToken(loginId, role.name());

        return ResponseEntity.ok(Map.of("accessToken", newAccessToken));
    }
}
