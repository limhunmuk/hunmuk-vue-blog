package home.hmvueblog.web.api.service;

import home.hmvueblog.domain.member.MemberRepository;
import home.hmvueblog.domain.member.dto.PasswordResetConfirmDto;
import home.hmvueblog.domain.member.entity.Member;
import home.hmvueblog.web.util.EmailMasker;
import home.hmvueblog.web.util.JwtTokenUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 비밀번호 찾기 (메일로 재설정 링크 발송 → 링크에서 새 비밀번호 설정)
 *
 * 1) request : 가입된 이메일이면 30분짜리 1회용 링크를 메일로 보냄
 *              가입 여부와 관계없이 항상 같은 응답 → 어떤 이메일이 가입돼 있는지 알아낼 수 없게 함
 *              같은 이메일은 1분에 한 번만 (메일 폭탄 방지)
 * 2) verify  : 링크를 열었을 때 유효한지 미리 확인 (만료/사용됨 안내용)
 * 3) confirm : 새 비밀번호로 변경. 비밀번호가 바뀌면 토큰의 지문(fp)이 달라져 같은 링크는 다시 못 씀
 *
 * app.mail.enabled=false (기본) 이면 메일 대신 서버 콘솔에 링크를 출력 → 메일 설정 전에도 개발/테스트 가능
 */
@Slf4j
@Service
public class PasswordResetService {

    private static final String INVALID_LINK = "재설정 링크가 만료되었거나 이미 사용되었습니다. 비밀번호 찾기를 다시 진행해주세요.";
    private static final long REQUEST_INTERVAL_SECONDS = 60;

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenUtil jwtTokenUtil;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    private final String frontUrl;
    private final boolean mailEnabled;
    private final boolean showDevLink;
    private final String mailFrom;

    /** 이메일별 마지막 요청 시각 (1분 제한) */
    private final Map<String, Instant> lastRequestAt = new ConcurrentHashMap<>();
    /** 메일 발송은 별도 스레드 → 가입 여부에 따라 응답 시간이 달라지지 않게 */
    private final ExecutorService mailExecutor = Executors.newFixedThreadPool(2);

    public PasswordResetService(MemberRepository memberRepository,
                                PasswordEncoder passwordEncoder,
                                JwtTokenUtil jwtTokenUtil,
                                ObjectProvider<JavaMailSender> mailSenderProvider,
                                @Value("${app.front-url:http://localhost:5173}") String frontUrl,
                                @Value("${app.mail.enabled:false}") boolean mailEnabled,
                                @Value("${app.mail.show-dev-link:false}") boolean showDevLink,
                                @Value("${spring.mail.username:}") String mailFrom) {
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenUtil = jwtTokenUtil;
        this.mailSenderProvider = mailSenderProvider;
        this.frontUrl = frontUrl.replaceAll("/+$", "");
        this.mailEnabled = mailEnabled;
        this.showDevLink = showDevLink;
        this.mailFrom = mailFrom;
    }

    /**
     * 1) 재설정 메일 요청 (응답은 항상 동일)
     * @return 개발용 링크 - 메일 발송이 꺼져 있고 app.mail.show-dev-link=true 일 때만 값이 있음 (화면에 바로 표시용)
     */
    public Optional<String> requestReset(String rawEmail) {
        String email = rawEmail.trim();
        String key = email.toLowerCase(Locale.ROOT);

        Instant now = Instant.now();
        Instant last = lastRequestAt.get(key);
        if (last != null && last.plusSeconds(REQUEST_INTERVAL_SECONDS).isAfter(now)) {
            throw new IllegalArgumentException("잠시 후 다시 시도해주세요. (같은 이메일은 1분에 한 번 요청할 수 있습니다)");
        }
        if (lastRequestAt.size() > 10_000) {
            lastRequestAt.clear();
        }
        lastRequestAt.put(key, now);

        Optional<Member> found = memberRepository.findByLoginId(email);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        Member member = found.get();
        String token = jwtTokenUtil.createPasswordResetToken(member.getLoginId(), fingerprint(member.getPassword()));
        String link = frontUrl + "/reset-password?token=" + token;
        mailExecutor.submit(() -> send(member, link));

        // ⚠ 개발용: 메일을 못 보내는 상태에서만 링크를 응답에 실어 화면에 표시
        //    (누구나 남의 비밀번호를 바꿀 수 있게 되므로 배포 환경에서는 절대 켜지 말 것.
        //     MAIL_ENABLED=true 로 메일을 켜면 이 설정과 관계없이 자동으로 안 나감)
        boolean mailOff = !mailEnabled || mailSenderProvider.getIfAvailable() == null;
        return mailOff && showDevLink ? Optional.of(link) : Optional.empty();
    }

    /** 2) 링크 유효성 확인 → 가린 이메일 반환 (화면에 "누구의 비밀번호를 바꾸는지" 표시용) */
    @Transactional(readOnly = true)
    public String verify(String token) {
        return EmailMasker.mask(findMemberByToken(token).getLoginId());
    }

    /** 3) 새 비밀번호 설정 */
    @Transactional
    public void confirm(PasswordResetConfirmDto dto) {
        Member member = findMemberByToken(dto.getToken());

        if (!dto.getNewPassword().equals(dto.getConfirmPassword())) {
            throw new IllegalArgumentException("새 비밀번호와 확인 값이 일치하지 않습니다.");
        }
        if (passwordEncoder.matches(dto.getNewPassword(), member.getPassword())) {
            throw new IllegalArgumentException("기존 비밀번호와 다른 비밀번호를 입력해주세요.");
        }
        member.changePassword(passwordEncoder.encode(dto.getNewPassword()));
        log.info("비밀번호 재설정 완료: {}", EmailMasker.mask(member.getLoginId()));
    }

    private Member findMemberByToken(String token) {
        JwtTokenUtil.PasswordResetClaims claims = jwtTokenUtil.parsePasswordResetToken(token);
        if (claims == null) {
            throw new IllegalArgumentException(INVALID_LINK);
        }
        Member member = memberRepository.findByLoginId(claims.loginId())
                .orElseThrow(() -> new IllegalArgumentException(INVALID_LINK));
        // 토큰 발급 후 비밀번호가 바뀌었으면(= 이미 사용한 링크) 거부
        if (!fingerprint(member.getPassword()).equals(claims.fingerprint())) {
            throw new IllegalArgumentException(INVALID_LINK);
        }
        return member;
    }

    private void send(Member member, String link) {
        long minutes = jwtTokenUtil.getPasswordResetExpirationMinutes();
        JavaMailSender sender = mailSenderProvider.getIfAvailable();

        if (!mailEnabled || sender == null) {
            // 개발용: 메일 대신 콘솔에 출력 (운영에서는 MAIL_ENABLED=true 로 메일 발송)
            log.warn("[비밀번호 재설정] 메일 발송 꺼짐(app.mail.enabled=false) → 링크를 콘솔에 출력합니다. 대상={} 링크={}",
                    EmailMasker.mask(member.getLoginId()), link);
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            if (mailFrom != null && !mailFrom.isBlank()) {
                message.setFrom(mailFrom);
            }
            message.setTo(member.getLoginId());
            message.setSubject("[내 블로그] 비밀번호 재설정 안내");
            message.setText("""
                    안녕하세요, %s 님.

                    아래 링크에서 새 비밀번호를 설정해주세요. (%d분 동안 1회만 사용할 수 있습니다)

                    %s

                    본인이 요청하지 않았다면 이 메일은 무시하셔도 됩니다. 비밀번호는 바뀌지 않습니다.
                    """.formatted(
                    member.getNickName() != null ? member.getNickName() : "회원",
                    minutes, link));
            sender.send(message);
            log.info("비밀번호 재설정 메일 발송: {}", EmailMasker.mask(member.getLoginId()));
        } catch (Exception e) {
            log.error("비밀번호 재설정 메일 발송 실패: {} - {}", EmailMasker.mask(member.getLoginId()), e.getMessage());
        }
    }

    /** 비밀번호 해시의 지문 (해시 자체를 토큰에 넣지 않기 위해 한 번 더 해시) */
    private static String fingerprint(String passwordHash) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(String.valueOf(passwordHash).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest).substring(0, 16);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
