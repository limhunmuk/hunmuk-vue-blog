package home.hmvueblog.web.filter;

import home.hmvueblog.web.util.JwtTokenUtil;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class JwtAuthorizationFilter extends OncePerRequestFilter {

    private final JwtTokenUtil jwtTokenUtil;

    public JwtAuthorizationFilter(JwtTokenUtil jwtTokenUtil) {
        this.jwtTokenUtil = jwtTokenUtil;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");
        String refreshTokenHeader = request.getHeader("refreshToken");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
        //if (authHeader != null) {
            try {

                String jwtToken = authHeader.substring(7); // "Bearer " 제거
                String username = jwtTokenUtil.getToken(jwtToken);

                if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                    if (jwtTokenUtil.validateToken(jwtToken)) {
                        // 토큰의 role(USER/ADMIN)에 ROLE_ 접두사를 붙여 권한으로 등록 → hasRole("ADMIN") 동작
                        String role = jwtTokenUtil.getRole(jwtToken);
                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(username, null,
                                        AuthorityUtils.createAuthorityList("ROLE_" + role));
                        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    }
                }
            }catch (JwtException e){

                e.printStackTrace();

                // 액세스 토큰이 만료된 경우 리프레시 토큰으로 새로운 액세스 토큰 발급
                if (refreshTokenHeader != null) {
                    try {
                        //String refreshToken = refreshTokenHeader.substring(7); // "Bearer " 제거
                        String refreshToken = refreshTokenHeader;
                        String username = jwtTokenUtil.getToken(refreshToken);

                        if (username != null && jwtTokenUtil.validateToken(refreshToken)) {
                            // 새로운 액세스 토큰 발급 후, 응답 헤더에 추가
                            String newAccessToken = jwtTokenUtil.createToken(username, jwtTokenUtil.getRole(refreshToken));
                            response.setHeader("Authorization", newAccessToken);
                        }
                    } catch (JwtException ex) {
                        ex.printStackTrace();
                        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                        return;
                    }
                } else {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    return;
                }
            }
        }
        chain.doFilter(request, response);
    }
}
