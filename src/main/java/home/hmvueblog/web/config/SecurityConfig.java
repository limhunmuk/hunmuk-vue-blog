package home.hmvueblog.web.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import home.hmvueblog.domain.member.MemberRepository;
import home.hmvueblog.web.filter.JwtAuthenticationFilter;
import home.hmvueblog.web.filter.JwtAuthorizationFilter;
import home.hmvueblog.web.util.JwtTokenUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;


@Configuration
@RequiredArgsConstructor
@EnableWebSecurity
@EnableMethodSecurity // @PreAuthorize, @PostAuthorize, @Secured, @RolesAllowed 사용 가능하도록 하는 어노테이션
public class SecurityConfig {

    private final ObjectMapper objectMapper;
    private final MemberRepository userRepository;
    private final MemberDetailsService userDetailsService;
    private final JwtTokenUtil jwtTokenUtil;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        // JwtAuthorizationFilter는 모든 요청에서 토큰을 검증하기 위해 추가됩니다.
        JwtAuthorizationFilter jwtAuthorizationFilter = new JwtAuthorizationFilter(jwtTokenUtil);

        // 로그인 필터는 JwtAuthenticationFilter에서 처리합니다.
        JwtAuthenticationFilter jwtAuthenticationFilter =
                new JwtAuthenticationFilter(authenticationManager(), jwtTokenUtil, userRepository, objectMapper,"/api/login");

//        jwtAuthenticationFilter.setAuthenticationSuccessHandler(new LoginSuccessHandler(userRepository));

        return http
                .authorizeHttpRequests(

                        auth -> auth
                                //.anyRequest().permitAll() // 모든 요청에 대해 인증을 요구하지 않음
                                //auth.requestMatchers("/api/login").permitAll()
                                //.requestMatchers("/api/signup").authenticated()
                                //auth.anyRequest().permitAll() // 모든 요청에 대해 인증을 요구하지 않음
                                .requestMatchers("**.html").permitAll()
                                .requestMatchers("/error").permitAll() // 서버 오류(500 등)가 403 으로 가려지지 않도록 에러 응답 경로 허용
                                .requestMatchers("/", "/api/login", "/api/signup").permitAll() // 로그인 요청은 인증 필요 없음
                                .requestMatchers(HttpMethod.POST, "/api/auth/password-reset/**").permitAll() // 비밀번호 찾기 (비로그인)
                                .requestMatchers(HttpMethod.POST, "/api/auth/refresh").permitAll() // 토큰 재발급 (액세스 토큰 만료 상태로 호출되므로 인증 없이 허용)
                                .requestMatchers((HttpMethod.GET), "/api/post/**", "/api/notice/**").permitAll() // 게시글 조회는 인증 필요 없음
                                .requestMatchers(HttpMethod.GET, "/api/weather", "/api/portfolio").permitAll() // 메인 홈 날씨 위젯, 포트폴리오 (비로그인 허용)
                                .requestMatchers("/api/chat/**").permitAll() // AI 챗봇, 문의하기 (비로그인 허용, 횟수 제한은 서비스에서)
                                .requestMatchers(HttpMethod.POST, "/api/notice/*/like").authenticated() // 공지 좋아요는 로그인한 누구나 (아래 관리자 규칙보다 먼저 와야 함)
                                .requestMatchers(HttpMethod.POST, "/api/notice", "/api/notice/**").hasRole("ADMIN") // 공지 작성은 관리자만
                                .requestMatchers(HttpMethod.PUT, "/api/notice", "/api/notice/**").hasRole("ADMIN") // 공지 수정은 관리자만
                                .requestMatchers(HttpMethod.DELETE, "/api/notice", "/api/notice/**").hasRole("ADMIN") // 공지 삭제는 관리자만
                                // 회원 목록/상세/수정(ID 지정) API 는 관리자 전용. 본인 정보는 /api/me 사용
                                .requestMatchers("/api/member", "/api/member/**").hasRole("ADMIN")
                                //.requestMatchers((HttpMethod.POST), "/api/post/**", "/api/notice/**").authenticated() // 게시글 작성은 인증 필요
                                //.requestMatchers((HttpMethod.PUT), "/api/post/**", "/api/notice/**").authenticated() // 게시글 수정은 인증 필요
                                //.requestMatchers((HttpMethod.DELETE), "/api/post/**", "/api/notice/**").authenticated() // 게시글 삭제는 인증 필요
                                //.requestMatchers("/api/member/**").authenticated() // 회원 관련 요청은 인증 필요
                                //.requestMatchers("/api/admin/**").hasRole("ADMIN") // 관리자 요청은 ADMIN 권한 필요'
                                .anyRequest().authenticated() // 다른 모든 요청은 인증 필요

                             // 다른 모든 요청은 인증 필요
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class) // 로그인 필터 먼저 추가
                .addFilterBefore(jwtAuthorizationFilter, UsernamePasswordAuthenticationFilter.class) // JWT 인증 필터 추가
                .rememberMe(rm -> rm.rememberMeParameter("remember-me")
                        .alwaysRemember(false)
                        .tokenValiditySeconds(60*5)
                )
                .sessionManagement(session -> {
                    session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED); // 필요한 경우에만 세션 생성
                    session.maximumSessions(1) // 사용자당 세션 하나로 제한
                            .maxSessionsPreventsLogin(true); // 세션 초과 시 로그인 차단
                })
                .csrf(AbstractHttpConfigurer::disable)
                .build();
    }

    @Bean
    public AuthenticationManager authenticationManager() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return new ProviderManager(provider);
    }


    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // vue js 설정시 추가해줘야 됨
    // https://subbak2.com/11
    @Bean
    public WebSecurityCustomizer webSecurityCustomizer() {
        return (web) -> web.ignoring().requestMatchers(
                // 원하는 URL들
                "swagger-ui.html",      // Swagger 사용 시
                "/index.html",          // Front-end에서 빌드된 static 파일
                "/favicon.ico",         // 아이콘 파일
                "/css/**",              // CSS 파일
                "/fonts/**",            // 폰트 파일
                "/img/**",              // 이미지 파일
                "/js/**",                // JavaScript 파일
                "/assets/**",           // 기타 자원 파일
                "/docs/**"

        );
    }
}
