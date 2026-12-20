package home.hmvueblog.web.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.Key;
import java.util.Date;

@Slf4j
@Component
public class JwtTokenUtil {

    /**
     * 서명 키: application.yml 의 app.jwt.secret (환경변수 JWT_SECRET 로 덮어씀)
     * 코드에 키를 두지 않는다. 운영에서는 반드시 JWT_SECRET 을 새 값으로 지정할 것.
     */
    private final String jwtSecret;
    /** 비밀번호 재설정 토큰 전용 키 (로그인 토큰 키에서 파생, 서로 호환 안 됨) */
    private final Key resetKey;

    public JwtTokenUtil(@Value("${app.jwt.secret}") String jwtSecret) {
        if (jwtSecret == null || jwtSecret.isBlank()) {
            throw new IllegalStateException("app.jwt.secret(JWT_SECRET) 이 설정되지 않았습니다.");
        }
        this.jwtSecret = jwtSecret;
        this.resetKey = Keys.hmacShaKeyFor(sha512(RESET_PURPOSE + ":" + jwtSecret));
        if (sha256Hex(jwtSecret).equals(DEV_DEFAULT_SECRET_SHA256)) {
            log.warn("JWT 서명 키가 개발용 기본값입니다. 운영 환경에서는 JWT_SECRET 환경변수로 새 키를 지정하세요.");
        }
    }

    /** application.yml 개발용 기본 키의 SHA-256 (키 자체는 코드에 두지 않고, 운영에서 기본 키를 쓰면 경고만 함) */
    private static final String DEV_DEFAULT_SECRET_SHA256 = "0d266279061086c5d3ed78305c24fb1e4777fd2b978c67dfd6c4a4028239e925";

    private long jwtExpirationMs = 86400000L; // 엑세스 토큰 만료 시간: 24시간
    private long refreshTokenExpirationMs = 2592000000L; // 리프레시 토큰 만료 시간: 30일

   // private long jwtExpirationMs = 180000L; // 엑세스 토큰 만료 시간: 3분
   // private long refreshTokenExpirationMs = 600000L; // 리프레시 토큰 만료 시간: 10분

    private static final String ROLE_CLAIM = "role";

    // JWT 토큰 생성 (role 은 접두사 없는 값: USER / ADMIN)
    public String createToken(String username, String role) {
        return Jwts.builder()
                .setSubject(username)
                .claim(ROLE_CLAIM, role)
                .setIssuedAt(new Date())
                .setExpiration(new Date((new Date()).getTime() + jwtExpirationMs))
                .signWith(SignatureAlgorithm.HS512, jwtSecret)
                .compact();
    }

    // 리프레시 토큰 생성 (재발급 시 권한을 유지하기 위해 role 포함)
    public String createRefreshToken(String username, String role) {
        return Jwts.builder()
                .setSubject(username)
                .claim(ROLE_CLAIM, role)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + refreshTokenExpirationMs)) // 7 days
                .signWith(SignatureAlgorithm.HS512, jwtSecret)
                .compact();
    }

    // JWT 토큰에서 사용자 이름 추출
    public String getToken(String token) {
        Claims claims = Jwts.parser()
                .setSigningKey(jwtSecret)
                .parseClaimsJws(token)
                .getBody();
        return claims.getSubject();
    }

    // JWT 토큰에서 권한(role) 추출. 예전에 발급된 토큰처럼 role 이 없으면 USER 로 간주
    public String getRole(String token) {
        Claims claims = Jwts.parser()
                .setSigningKey(jwtSecret)
                .parseClaimsJws(token)
                .getBody();
        String role = claims.get(ROLE_CLAIM, String.class);
        return role != null ? role : "USER";
    }

    // JWT 토큰 유효성 검사
    public boolean validateToken(String token) {
        try {
            Jwts.parser().setSigningKey(jwtSecret).parseClaimsJws(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ===================== 비밀번호 재설정 토큰 =====================
    // - 로그인 토큰과 "다른 키"로 서명 → 재설정 링크의 토큰을 로그인 토큰으로 쓸 수 없고, 그 반대도 불가
    // - fp(현재 비밀번호 해시의 지문)를 넣어 두어서, 비밀번호가 한 번 바뀌면 같은 링크는 더 이상 쓸 수 없음 (1회용)

    private static final String RESET_PURPOSE = "pwd-reset";
    private static final long RESET_EXPIRATION_MS = 30 * 60 * 1000L; // 30분

    /** 재설정 토큰 내용 */
    public record PasswordResetClaims(String loginId, String fingerprint) {
    }

    public String createPasswordResetToken(String loginId, String fingerprint) {
        return Jwts.builder()
                .setSubject(loginId)
                .claim("purpose", RESET_PURPOSE)
                .claim("fp", fingerprint)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + RESET_EXPIRATION_MS))
                .signWith(resetKey, SignatureAlgorithm.HS512)
                .compact();
    }

    /** 유효하지 않거나 만료됐으면 null */
    public PasswordResetClaims parsePasswordResetToken(String token) {
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(resetKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
            if (!RESET_PURPOSE.equals(claims.get("purpose", String.class))) {
                return null;
            }
            return new PasswordResetClaims(claims.getSubject(), claims.get("fp", String.class));
        } catch (Exception e) {
            return null;
        }
    }

    public long getPasswordResetExpirationMinutes() {
        return RESET_EXPIRATION_MS / 60_000;
    }

    private static byte[] sha512(String value) {
        try {
            return MessageDigest.getInstance("SHA-512").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String sha256Hex(String value) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
