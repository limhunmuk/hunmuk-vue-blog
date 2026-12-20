package home.hmvueblog.domain.portfolio;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 포트폴리오 (홈 소개 / 소개 / 프로젝트 화면)
 *
 * - 원본: classpath:portfolio/portfolio.json (파일만 고치면 화면 반영, DB 불필요)
 * - 서버에서 계산: 경력 개월 수, 기술별 사용 기간·프로젝트 수, 요약 통계
 *   → "숙련도 85%" 같은 근거 없는 숫자 대신 실제 프로젝트 이력에서 나온 숫자를 보여줌
 * - 재직 중/진행 중 기간은 오늘 기준으로 계산되므로 매번 새로 계산 (데이터가 작아서 비용 없음)
 */
@Slf4j
@Service
public class PortfolioService {

    private static final String RESOURCE = "portfolio/portfolio.json";

    private final PortfolioData data;

    public PortfolioService(ObjectMapper objectMapper) throws IOException {
        try (InputStream in = new ClassPathResource(RESOURCE).getInputStream()) {
            this.data = objectMapper.readValue(in, PortfolioData.class);
        }
        log.info("포트폴리오 데이터 로드: 경력 {}건, 프로젝트 {}건", data.careers().size(), data.projects().size());
    }

    /** 챗봇 등 다른 기능에서 원본을 쓸 때 */
    public PortfolioData getRawData() {
        return data;
    }

    public PortfolioDto getPortfolio() {
        YearMonth now = YearMonth.now();

        List<PortfolioDto.CareerView> careers = data.careers().stream()
                .map(c -> new PortfolioDto.CareerView(c.company(), c.position(), c.start(), c.end(),
                        c.end() == null, months(c.start(), c.end(), now), c.summary()))
                .toList();

        // 프로젝트: 최신순 (진행 중이 맨 위)
        List<PortfolioData.Project> projects = data.projects().stream()
                .sorted(Comparator.comparing((PortfolioData.Project p) -> p.end() == null ? "9999-99" : p.end())
                        .thenComparing(PortfolioData.Project::start)
                        .reversed())
                .toList();

        List<PortfolioDto.SkillGroup> skills = buildSkills(projects, now);

        int careerMonths = careers.stream().mapToInt(PortfolioDto.CareerView::months).sum();
        int leadCount = (int) projects.stream()
                .filter(p -> p.role() != null && (p.role().contains("PL") || p.role().contains("PM")))
                .count();
        int skillCount = skills.stream().mapToInt(g -> g.items().size()).sum();

        return new PortfolioDto(
                data.profile(),
                new PortfolioDto.Stats(careerMonths, projects.size(), leadCount, skillCount),
                careers,
                projects,
                skills,
                data.certifications());
    }

    /** skillCatalog 순서대로, 실제로 쓴 프로젝트가 있는 기술만 */
    private List<PortfolioDto.SkillGroup> buildSkills(List<PortfolioData.Project> projects, YearMonth now) {
        Map<String, List<PortfolioDto.Skill>> grouped = new LinkedHashMap<>();

        for (PortfolioData.SkillCatalogItem item : data.skillCatalog()) {
            List<PortfolioData.Project> used = projects.stream()
                    .filter(p -> p.stack() != null && p.stack().contains(item.name()))
                    .toList();
            if (used.isEmpty()) {
                continue;
            }

            List<YearMonth[]> ranges = used.stream()
                    .map(p -> new YearMonth[]{YearMonth.parse(p.start()), p.end() == null ? now : YearMonth.parse(p.end())})
                    .toList();

            String firstUsed = used.stream().map(PortfolioData.Project::start).min(String::compareTo).orElse(null);
            boolean inUse = used.stream().anyMatch(p -> p.end() == null);
            String lastUsed = inUse ? null : used.stream().map(PortfolioData.Project::end)
                    .filter(Objects::nonNull).max(String::compareTo).orElse(null);

            grouped.computeIfAbsent(item.category(), k -> new ArrayList<>())
                    .add(new PortfolioDto.Skill(item.name(), mergedMonths(ranges), used.size(),
                            used.stream().map(PortfolioData.Project::id).toList(),
                            firstUsed, lastUsed, inUse));
        }

        return grouped.entrySet().stream()
                .map(e -> new PortfolioDto.SkillGroup(e.getKey(),
                        e.getValue().stream()
                                .sorted(Comparator.comparingInt(PortfolioDto.Skill::months).reversed())
                                .toList()))
                .toList();
    }

    /** 시작~종료 개월 수 (양 끝 포함: 2022-12 ~ 2025-05 → 30개월) */
    static int months(String start, String end, YearMonth now) {
        YearMonth s = YearMonth.parse(start);
        YearMonth e = end == null ? now : YearMonth.parse(end);
        return (int) (e.getYear() * 12L + e.getMonthValue() - (s.getYear() * 12L + s.getMonthValue())) + 1;
    }

    /** 겹치는 기간은 한 번만 세서 합산 */
    static int mergedMonths(List<YearMonth[]> ranges) {
        List<YearMonth[]> sorted = ranges.stream().sorted(Comparator.comparing(r -> r[0])).toList();
        int total = 0;
        YearMonth curStart = null;
        YearMonth curEnd = null;
        for (YearMonth[] r : sorted) {
            if (curEnd == null || r[0].isAfter(curEnd.plusMonths(1))) {
                if (curEnd != null) {
                    total += span(curStart, curEnd);
                }
                curStart = r[0];
                curEnd = r[1];
            } else if (r[1].isAfter(curEnd)) {
                curEnd = r[1];
            }
        }
        if (curEnd != null) {
            total += span(curStart, curEnd);
        }
        return total;
    }

    private static int span(YearMonth s, YearMonth e) {
        return (int) (e.getYear() * 12L + e.getMonthValue() - (s.getYear() * 12L + s.getMonthValue())) + 1;
    }
}
