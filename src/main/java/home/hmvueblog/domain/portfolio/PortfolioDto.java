package home.hmvueblog.domain.portfolio;

import java.util.List;

/**
 * GET /api/portfolio 응답
 * 원본 데이터 + 서버에서 계산한 값(경력 기간, 기술별 사용 기간/프로젝트 수, 요약 통계)
 */
public record PortfolioDto(
        PortfolioData.Profile profile,
        Stats stats,
        List<CareerView> careers,
        List<PortfolioData.Project> projects,
        List<SkillGroup> skills,
        List<PortfolioData.Certification> certifications
) {

    /** 첫 화면 숫자 카드 */
    public record Stats(int careerMonths, int projectCount, int leadCount, int skillCount) {
    }

    /** 경력 + 근무 개월 수 */
    public record CareerView(String company, String position, String start, String end,
                             boolean current, int months, List<String> summary) {
    }

    /** 카테고리별 기술 */
    public record SkillGroup(String category, List<Skill> items) {
    }

    /**
     * 기술 하나: 숙련도 % 같은 주관적 숫자 대신, 실제로 쓴 프로젝트에서 계산한 근거
     * @param months     이 기술을 쓴 프로젝트 기간의 합 (겹치는 기간은 한 번만)
     * @param projectIds 이 기술을 쓴 프로젝트 (화면에서 프로젝트로 연결)
     * @param lastUsed   마지막 사용 (yyyy-MM, 진행 중이면 null)
     */
    public record Skill(String name, int months, int projectCount, List<String> projectIds,
                        String firstUsed, String lastUsed, boolean inUse) {
    }
}
