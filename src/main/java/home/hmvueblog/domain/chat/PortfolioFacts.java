package home.hmvueblog.domain.chat;

import home.hmvueblog.domain.portfolio.PortfolioData;
import home.hmvueblog.domain.portfolio.PortfolioDto;
import home.hmvueblog.domain.portfolio.PortfolioService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 챗봇이 "정확해야 하는" 사실 (portfolio.json 에서 계산)
 * - 시스템 프롬프트의 [미리 정리한 목록] (ChatPromptBuilder)
 * - 모델을 거치지 않는 직접 답변 (ChatRouter)
 * 두 곳이 같은 기준을 쓰도록 한 곳에 모음
 */
@Component
public class PortfolioFacts {

    /** 역할 그룹 (표시 순서) */
    public static final List<String> ROLES = List.of("PL", "PM", "개발", "제안", "운영");

    private final PortfolioService portfolioService;

    public PortfolioFacts(PortfolioService portfolioService) {
        this.portfolioService = portfolioService;
    }

    public PortfolioData data() {
        return portfolioService.getRawData();
    }

    public String contactEmail() {
        String e = data().profile().contactEmail();
        return e == null ? "" : e;
    }

    /** 역할 기준: PL / PM / 제안(유형이 제안) / 운영(역할이 운영) / 나머지는 개발 */
    public static String roleGroup(PortfolioData.Project pr) {
        String role = nz(pr.role());
        String type = nz(pr.type());
        if (role.contains("PL")) return "PL";
        if (role.contains("PM")) return "PM";
        if (type.contains("제안") || role.contains("제안")) return "제안";
        if (role.contains("운영")) return "운영"; // 유형이 "운영·고도화"여도 역할이 개발이면 개발
        return "개발";
    }

    /** 역할별 프로젝트 (최신순, portfolio.json 순서 유지) */
    public Map<String, List<PortfolioData.Project>> projectsByRole() {
        Map<String, List<PortfolioData.Project>> byRole = new LinkedHashMap<>();
        ROLES.forEach(r -> byRole.put(r, new ArrayList<>()));
        data().projects().forEach(pr -> byRole.get(roleGroup(pr)).add(pr));
        return byRole;
    }

    /** 기술 (카테고리 포함) - 사용 기간·프로젝트 수는 PortfolioService 계산값 */
    public record SkillFact(String category, PortfolioDto.Skill skill) {
    }

    public List<SkillFact> skills() {
        List<SkillFact> out = new ArrayList<>();
        for (PortfolioDto.SkillGroup g : portfolioService.getPortfolio().skills()) {
            g.items().forEach(s -> out.add(new SkillFact(g.category(), s)));
        }
        return out;
    }

    public Optional<PortfolioData.Project> project(String id) {
        return data().projects().stream().filter(p -> p.id().equals(id)).findFirst();
    }

    public static String period(String start, String end) {
        return start + " ~ " + (end == null ? "현재" : end);
    }

    public static String months(int m) {
        int y = m / 12;
        int r = m % 12;
        return y == 0 ? r + "개월" : (r == 0 ? y + "년" : y + "년 " + r + "개월");
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
