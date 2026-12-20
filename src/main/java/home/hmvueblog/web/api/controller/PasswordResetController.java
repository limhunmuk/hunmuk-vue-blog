package home.hmvueblog.web.api.controller;

import home.hmvueblog.domain.member.dto.PasswordResetConfirmDto;
import home.hmvueblog.domain.member.dto.PasswordResetRequestDto;
import home.hmvueblog.web.api.service.PasswordResetService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 비밀번호 찾기 (로그인 없이 호출 - SecurityConfig permitAll)
 *
 * POST /api/auth/password-reset/request  { email }                              → 재설정 메일 발송
 * POST /api/auth/password-reset/verify   { token }                              → 링크 유효성 확인
 * POST /api/auth/password-reset/confirm  { token, newPassword, confirmPassword } → 새 비밀번호 설정
 */
@RestController
@RequestMapping("/api/auth/password-reset")
@RequiredArgsConstructor
public class PasswordResetController {

    private final PasswordResetService passwordResetService;

    @PostMapping("/request")
    public ResponseEntity<Map<String, String>> request(@Validated @RequestBody PasswordResetRequestDto dto) {
        Optional<String> devLink = passwordResetService.requestReset(dto.getEmail());
        // 가입 여부와 관계없이 같은 메시지 (가입된 이메일을 알아낼 수 없게)
        Map<String, String> body = new HashMap<>();
        body.put("message", "입력하신 이메일로 가입된 계정이 있으면 비밀번호 재설정 메일을 보냈습니다. 메일함(스팸함 포함)을 확인해주세요.");
        devLink.ifPresent(link -> body.put("devLink", link)); // 개발용 (메일 발송 꺼짐 + show-dev-link=true 일 때만)
        return ResponseEntity.ok(body);
    }

    @PostMapping("/verify")
    public ResponseEntity<Map<String, String>> verify(@RequestBody Map<String, String> body) {
        String token = body.getOrDefault("token", "");
        return ResponseEntity.ok(Map.of("email", passwordResetService.verify(token)));
    }

    @PostMapping("/confirm")
    public ResponseEntity<Map<String, String>> confirm(@Validated @RequestBody PasswordResetConfirmDto dto) {
        passwordResetService.confirm(dto);
        return ResponseEntity.ok(Map.of("message", "비밀번호가 변경되었습니다. 새 비밀번호로 로그인해주세요."));
    }
}
