package home.hmvueblog.web.api.controller;

import home.hmvueblog.domain.portfolio.PortfolioDto;
import home.hmvueblog.domain.portfolio.PortfolioService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.TimeUnit;

/**
 * 포트폴리오 (로그인 없이 조회 - SecurityConfig permitAll)
 * GET /api/portfolio → 프로필, 요약 통계, 경력, 프로젝트, 기술 스택, 자격증
 */
@RestController
@RequiredArgsConstructor
public class PortfolioController {

    private final PortfolioService portfolioService;

    @GetMapping("/api/portfolio")
    public ResponseEntity<PortfolioDto> portfolio() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(10, TimeUnit.MINUTES).cachePublic())
                .body(portfolioService.getPortfolio());
    }
}
