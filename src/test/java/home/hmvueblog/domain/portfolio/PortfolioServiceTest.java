package home.hmvueblog.domain.portfolio;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PortfolioServiceTest {

    private static final YearMonth NOW = YearMonth.of(2026, 12);

    @Test
    void 근무_개월수는_시작과_끝_달을_모두_포함한다() {
        assertThat(PortfolioService.months("2022-12", "2025-05", NOW)).isEqualTo(30); // 2년 6개월
        assertThat(PortfolioService.months("2019-03", "2020-07", NOW)).isEqualTo(17); // 1년 5개월
        assertThat(PortfolioService.months("2026-03", "2026-03", NOW)).isEqualTo(1);
    }

    @Test
    void 재직중이면_오늘까지_계산한다() {
        assertThat(PortfolioService.months("2025-08", null, NOW)).isEqualTo(17);
    }

    @Test
    void 겹치는_프로젝트_기간은_한_번만_센다() {
        List<YearMonth[]> ranges = List.of(
                new YearMonth[]{YearMonth.of(2024, 1), YearMonth.of(2024, 6)},   // 6
                new YearMonth[]{YearMonth.of(2024, 4), YearMonth.of(2024, 9)},   // 겹침 → 1~9월 = 9
                new YearMonth[]{YearMonth.of(2025, 1), YearMonth.of(2025, 2)});  // 떨어짐 → +2
        assertThat(PortfolioService.mergedMonths(ranges)).isEqualTo(11);
    }

    @Test
    void 바로_이어지는_기간은_합쳐서_센다() {
        List<YearMonth[]> ranges = List.of(
                new YearMonth[]{YearMonth.of(2023, 2), YearMonth.of(2023, 5)},
                new YearMonth[]{YearMonth.of(2023, 6), YearMonth.of(2023, 9)});
        assertThat(PortfolioService.mergedMonths(ranges)).isEqualTo(8);
    }

    @Test
    void 실제_포트폴리오_파일을_읽고_기술_스택을_계산한다() throws Exception {
        PortfolioService service = new PortfolioService(new ObjectMapper());
        PortfolioDto dto = service.getPortfolio();

        assertThat(dto.profile().name()).isNotBlank();
        assertThat(dto.projects()).isNotEmpty();
        assertThat(dto.stats().careerMonths()).isGreaterThan(12 * 12);
        // 프로젝트에 한 번도 안 나온 기술은 목록에 없어야 함
        assertThat(dto.skills()).allSatisfy(g -> assertThat(g.items()).allSatisfy(s -> assertThat(s.projectCount()).isPositive()));
        // 모든 프로젝트 id 는 유일해야 함 (화면에서 기술 → 프로젝트 연결용)
        assertThat(dto.projects().stream().map(PortfolioData.Project::id).distinct().count())
                .isEqualTo(dto.projects().size());
    }
}
