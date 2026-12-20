package home.hmvueblog.domain.portfolio;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * src/main/resources/portfolio/portfolio.json 원본 구조
 * (프로필 챗봇을 붙일 때도 이 데이터를 근거 자료로 그대로 사용)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PortfolioData(
        Profile profile,
        List<Career> careers,
        List<Project> projects,
        List<SkillCatalogItem> skillCatalog,
        List<Certification> certifications
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Profile(String name, String title, String headline, List<String> summary,
                          String currentPosition, String githubUrl, String contactEmail, String resumeUrl) {
    }

    /** start/end 는 "yyyy-MM", end 가 null 이면 재직 중 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Career(String company, String position, String start, String end, List<String> summary) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Project(String id, String name, String company, String start, String end,
                          String role, String type, boolean featured, String summary,
                          List<String> tasks, List<String> stack, List<String> achievements, String link) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SkillCatalogItem(String category, String name) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Certification(String name, String issuer, String date) {
    }
}
