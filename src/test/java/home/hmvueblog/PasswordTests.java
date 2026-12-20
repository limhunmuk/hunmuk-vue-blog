package home.hmvueblog;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 저장된(인코딩된) 비밀번호를 읽어와 PasswordEncoder.matches() 로 검증하는 테스트.
 * Spring 컨텍스트 없이 spring-security-crypto 만으로 동작한다.
 */
class PasswordTests {

    private PasswordEncoder bcrypt;
    private PasswordEncoder delegating;

    @BeforeEach
    void setUp() {
        bcrypt = new BCryptPasswordEncoder();                                  // "$2a$10$..." 형식
        delegating = PasswordEncoderFactories.createDelegatingPasswordEncoder(); // "{bcrypt}$2a$10$..." 형식
    }

    @Test
    @DisplayName("encode 후 matches 는 true, 같은 원문이라도 해시는 매번 다르다(salt)")
    void encodeAndMatch() {
        String raw = "1234";

        String hash1 = bcrypt.encode(raw);
        String hash2 = bcrypt.encode(raw);

        System.out.println("raw = " + raw);
        System.out.println("hash1 = " + hash1);

        assertThat(hash1).isNotEqualTo(hash2);           // salt 때문에 매번 다름
        assertThat(bcrypt.matches(raw, hash1)).isTrue();
        assertThat(bcrypt.matches(raw, hash2)).isTrue();
        assertThat(bcrypt.matches("wrong", hash1)).isFalse();
    }

    @Test
    @DisplayName("파일에서 '아이디,원문,해시' 를 읽어 검증")
    void readFromFileAndVerify(@TempDir Path tempDir) throws Exception {
        // 실제로는 src/test/resources/passwords.csv 등을 읽으면 된다.
        Path file = tempDir.resolve("passwords.csv");
        Files.write(file, List.of(
                "admin,admin1234," + bcrypt.encode("admin1234"),
                "user01,user!@#," + bcrypt.encode("user!@#")
        ), StandardCharsets.UTF_8);

        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            String[] cols = line.split(",", 3);   // 해시에 ',' 가 없으므로 3개로 분리
            String userId = cols[0];
            String raw = cols[1];
            String stored = cols[2];

            assertThat(bcrypt.matches(raw, stored))
                    .as("사용자 %s 비밀번호 검증", userId)
                    .isTrue();
        }
    }

    @ParameterizedTest(name = "[{index}] {0} -> {2}")
    @DisplayName("이미 저장돼 있는 고정 해시값 검증 (DB에서 복사해 온 값 붙여넣기)")
    @CsvSource({
            // 원문,        저장된 해시(DB 값 그대로),                                         기대결과
            "password,     $2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG,   true",
            "wrongpass,    $2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG,   false"
    })
    void verifyStoredHash(String raw, String storedHash, boolean expected) {
        assertThat(bcrypt.matches(raw.trim(), storedHash.trim())).isEqualTo(expected);
    }

    @Test
    @DisplayName("DelegatingPasswordEncoder: {id} 접두어로 알고리즘 판별")
    void delegatingEncoder() {
        String raw = "P@ssw0rd!";
        String encoded = delegating.encode(raw);

        assertThat(encoded).startsWith("{bcrypt}");
        assertThat(delegating.matches(raw, encoded)).isTrue();

        // 접두어 없는 기존 bcrypt 해시는 기본 설정으로는 매칭 실패(예외) → 레거시 데이터면 주의
        // 필요하면 ((DelegatingPasswordEncoder) delegating).setDefaultPasswordEncoderForMatches(bcrypt);
    }

    @Test
    @DisplayName("업그레이드 필요 여부(강도 변경 시)")
    void upgradeEncoding() {
        String oldHash = new BCryptPasswordEncoder(4).encode("pw");   // 낮은 strength 로 저장된 해시
        PasswordEncoder current = new BCryptPasswordEncoder(12);

        assertThat(current.matches("pw", oldHash)).isTrue();          // 검증은 통과
        assertThat(current.upgradeEncoding(oldHash)).isTrue();        // 재인코딩 권장
    }
}