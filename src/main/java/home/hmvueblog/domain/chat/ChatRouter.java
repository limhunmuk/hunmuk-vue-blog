package home.hmvueblog.domain.chat;

import home.hmvueblog.domain.portfolio.PortfolioData;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 질문 분류 → 정확해야 하는 질문은 모델을 거치지 않고 서버가 직접 답한다.
 *
 * 작은 로컬 모델(7~8B)로 시험해 보니 아래에서 자주 틀렸다:
 *   - 목록 질문 ("PL로 한 프로젝트", "Vue 경험") : 항목 누락·중복·다른 목록 섞기
 *   - 연락처 : 메일 주소 오타
 *   - 범위 밖 요청 (코드 작성 등) : 거절한다고 하고 코드를 써 줌
 * 이 세 가지는 portfolio.json 기반의 정해진 답으로 처리하고, 나머지 자유 질문만 모델에 보낸다.
 * (모델 호출이 없으니 빠르고, 하루 사용량에도 포함하지 않음)
 */
@Component
public class ChatRouter {

    /** 직접 답변 결과 (type 은 로그/분석용) */
    public record Routed(String type, String answer) {
    }

    // 범위 밖: 코드 작성·번역·풀이 요청
    private static final Pattern OFF_TOPIC = Pattern.compile(
            "(짜\\s*줘|짜\\s*주세요|짜\\s*봐|코드\\s*(를|좀)?\\s*(작성|만들|써)|구현해\\s*(줘|주세요)|함수\\s*(를|좀)?\\s*(만들|작성|짜)"
                    + "|번역|translate|풀어\\s*(줘|주세요)|계산해\\s*(줘|주세요)|알고리즘\\s*(문제|풀이))",
            Pattern.CASE_INSENSITIVE);
    // 포트폴리오 관련 단어가 있으면 범위 밖으로 보지 않음 (예: "프로젝트 목록 정리해줘")
    private static final Pattern PORTFOLIO_WORDS = Pattern.compile("(프로젝트|경력|이력|기술|스택|임훈묵|포트폴리오|사이트|블로그)");

    // 기술 스택 전체 ("주력 기술은?", "기술 스택 알려줘")
    private static final Pattern STACK = Pattern.compile("(주력|기술\\s*스택|스택|어떤\\s*기술|기술\\s*목록|쓸\\s*줄\\s*아는|다룰\\s*수\\s*있는)");

    // 연락
    private static final Pattern CONTACT = Pattern.compile(
            "(연락|문의|면접|채용\\s*제안|제안\\s*(하고|드리고)|이메일|메일\\s*주소|컨택|오퍼|이직)");

    // 역할 목록
    private static final Pattern ROLE_QUESTION = Pattern.compile("(프로젝트|맡|했|수행|경험|리딩|이끈|담당)");
    private static final Map<String, Pattern> ROLE_WORDS = new LinkedHashMap<>();

    // \b 는 한글도 글자로 봐서 "PL로" 에서 안 걸림 → 영문만 경계로 검사
    static {
        ROLE_WORDS.put("PL", Pattern.compile("((?<![A-Za-z])PL(?![A-Za-z])|프로젝트\\s*리더|파트\\s*리더|리딩)", Pattern.CASE_INSENSITIVE));
        ROLE_WORDS.put("PM", Pattern.compile("((?<![A-Za-z])PM(?![A-Za-z])|프로젝트\\s*매니저|사업\\s*관리)", Pattern.CASE_INSENSITIVE));
        ROLE_WORDS.put("제안", Pattern.compile("(제안\\s*(서|발표|업무|작업|경험|참여)|RFP)", Pattern.CASE_INSENSITIVE));
    }

    // 기술 이름의 한글/약칭 → portfolio.json 의 기술 이름
    private static final Map<String, String> SKILL_ALIASES = new LinkedHashMap<>();

    static {
        SKILL_ALIASES.put("스프링\\s*부트", "Spring Boot");
        SKILL_ALIASES.put("springboot", "Spring Boot");
        SKILL_ALIASES.put("전자정부\\s*프레임워크", "eGovFrame");
        SKILL_ALIASES.put("전자정부", "eGovFrame");
        SKILL_ALIASES.put("스프링", "Spring");
        SKILL_ALIASES.put("자바(?!\\s*스크립트)", "Java");
        SKILL_ALIASES.put("뷰\\s*js|뷰제이에스|vue", "Vue.js");
        SKILL_ALIASES.put("타입스크립트", "TypeScript");
        SKILL_ALIASES.put("마이바티스", "MyBatis");
        SKILL_ALIASES.put("아이바티스", "iBATIS");
        SKILL_ALIASES.put("쿼리\\s*dsl", "QueryDSL");
        SKILL_ALIASES.put("오라클", "Oracle");
        SKILL_ALIASES.put("마리아\\s*db", "MariaDB");
        SKILL_ALIASES.put("레디스", "Redis");
        SKILL_ALIASES.put("젠킨스", "Jenkins");
        SKILL_ALIASES.put("타임리프", "Thymeleaf");
        SKILL_ALIASES.put("넥사크로", "Nexacro");
        SKILL_ALIASES.put("코르도바", "Cordova");
        SKILL_ALIASES.put("하둡", "Hadoop");
        SKILL_ALIASES.put("나이파이", "NiFi");
        SKILL_ALIASES.put("엔진엑스", "Nginx");
        SKILL_ALIASES.put("웹로직", "WebLogic");
    }

    private final PortfolioFacts facts;

    public ChatRouter(PortfolioFacts facts) {
        this.facts = facts;
    }

    public Optional<Routed> route(String question) {
        String q = question.trim();

        if (OFF_TOPIC.matcher(q).find() && !PORTFOLIO_WORDS.matcher(q).find()) {
            return Optional.of(new Routed("off-topic", offTopic()));
        }

        // 기술 질문이 역할 질문보다 구체적이라 먼저 (예: "PL로 JPA 쓴 프로젝트" → 기술 기준 + 역할 표시)
        List<PortfolioFacts.SkillFact> skills = findSkills(q);
        if (!skills.isEmpty()) {
            return Optional.of(new Routed("skill", skillAnswer(skills)));
        }

        if (STACK.matcher(q).find()) {
            return Optional.of(new Routed("stack", stackAnswer()));
        }

        List<String> roles = ROLE_WORDS.entrySet().stream()
                .filter(e -> e.getValue().matcher(q).find())
                .map(Map.Entry::getKey)
                .toList();
        if (!roles.isEmpty() && ROLE_QUESTION.matcher(q).find()) {
            return Optional.of(new Routed("role", roleAnswer(roles)));
        }

        if (CONTACT.matcher(q).find()) {
            return Optional.of(new Routed("contact", contactAnswer()));
        }
        return Optional.empty();
    }

    // ===== 답변 만들기 =====

    private String offTopic() {
        return """
                죄송하지만 저는 임훈묵 님의 경력, 프로젝트, 기술 스택과 이 사이트에 대한 안내만 도와드릴 수 있어요.
                예를 들어 이렇게 물어봐 주세요.
                - "PL로 맡은 프로젝트는?"
                - "Spring Boot로 한 프로젝트 알려줘"
                - "이 사이트는 어떻게 만들었나요?\"""";
    }

    /** 카테고리별로 사용 기간이 긴 기술 (최대 5개) */
    private String stackAnswer() {
        Map<String, List<PortfolioFacts.SkillFact>> byCategory = new LinkedHashMap<>();
        facts.skills().forEach(f -> byCategory.computeIfAbsent(f.category(), k -> new ArrayList<>()).add(f));

        StringBuilder sb = new StringBuilder("프로젝트 이력에서 계산한 기술별 사용 기간이에요. (괄호: 사용 기간 합계 · 프로젝트 수)\n");
        byCategory.forEach((category, list) -> {
            sb.append("- ").append(category).append(": ");
            sb.append(list.stream()
                    .sorted((a, b) -> b.skill().months() - a.skill().months())
                    .limit(5)
                    .map(f -> f.skill().name() + "(" + PortfolioFacts.months(f.skill().months()) + " · " + f.skill().projectCount() + "개)")
                    .collect(Collectors.joining(", ")));
            sb.append('\n');
        });
        sb.append("\n기술 이름으로 물어보시면 해당 프로젝트를 알려드려요. 예: \"JPA로 한 프로젝트는?\"\n");
        sb.append("[기술 스택 전체 보기](/about)");
        return sb.toString();
    }

    private String contactAnswer() {
        String email = facts.contactEmail();
        return """
                채용 제안이나 면접 문의는 챗봇 창 위쪽의 "문의하기" 버튼으로 바로 메일을 보내실 수 있어요.
                메일로 직접 연락하셔도 됩니다: [%s](mailto:%s)
                회사명, 담당 업무, 연락 가능한 시간을 함께 적어 주시면 빠르게 답변드릴게요.""".formatted(email, email);
    }

    private String roleAnswer(List<String> roles) {
        Map<String, List<PortfolioData.Project>> byRole = facts.projectsByRole();
        StringBuilder sb = new StringBuilder();
        for (String role : roles) {
            List<PortfolioData.Project> list = byRole.get(role);
            if (!sb.isEmpty()) sb.append("\n\n");
            sb.append(roleTitle(role)).append(" 프로젝트는 ").append(list.size()).append("개예요.\n");
            for (PortfolioData.Project p : list) {
                sb.append("- [").append(p.name()).append("](/projects#").append(p.id()).append(") (")
                        .append(PortfolioFacts.period(p.start(), p.end())).append(")");
                if (p.summary() != null && !p.summary().isBlank()) {
                    sb.append(": ").append(p.summary());
                }
                sb.append('\n');
            }
        }
        sb.append("\n[전체 프로젝트 보기](/projects?role=")
                .append(roles.contains("제안") && roles.size() == 1 ? "proposal" : "lead").append(")");
        return sb.toString();
    }

    private static String roleTitle(String role) {
        return switch (role) {
            case "PL" -> "PL(파트 리더)로 수행한";
            case "PM" -> "PM으로 수행한";
            case "제안" -> "제안 업무(RFP 분석·제안서·발표)로 참여한";
            default -> role + " 역할의";
        };
    }

    private String skillAnswer(List<PortfolioFacts.SkillFact> skills) {
        StringBuilder sb = new StringBuilder();
        for (PortfolioFacts.SkillFact f : skills) {
            var s = f.skill();
            if (!sb.isEmpty()) sb.append("\n\n");
            sb.append("네, ").append(s.name()).append("는 프로젝트 ").append(s.projectCount()).append("개에서 사용했어요")
                    .append(" (사용 기간 합계 ").append(PortfolioFacts.months(s.months()))
                    .append(s.inUse() ? ", 현재 사용 중" : "").append(").\n");
            for (String id : s.projectIds()) {
                facts.project(id).ifPresent(p -> sb.append("- [").append(p.name()).append("](/projects#").append(p.id())
                        .append(") (").append(PortfolioFacts.period(p.start(), p.end()))
                        .append(", ").append(p.role()).append(")\n"));
            }
            sb.append("[").append(s.name()).append(" 프로젝트만 보기](/projects?skill=")
                    .append(URLEncoder.encode(s.name(), StandardCharsets.UTF_8).replace("+", "%20")).append(")");
        }
        return sb.toString();
    }

    // ===== 기술 이름 찾기 =====

    /** 질문에 나온 기술 (긴 이름 먼저: "Spring Boot" 를 찾으면 "Spring" 은 따로 세지 않음) */
    List<PortfolioFacts.SkillFact> findSkills(String question) {
        String text = question.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, String> alias : SKILL_ALIASES.entrySet()) {
            text = Pattern.compile(alias.getKey(), Pattern.CASE_INSENSITIVE).matcher(text)
                    .replaceAll(" " + alias.getValue().toLowerCase(Locale.ROOT) + " ");
        }

        List<PortfolioFacts.SkillFact> all = new ArrayList<>(facts.skills());
        all.sort((a, b) -> b.skill().name().length() - a.skill().name().length());

        List<PortfolioFacts.SkillFact> found = new ArrayList<>();
        for (PortfolioFacts.SkillFact f : all) {
            String name = f.skill().name().toLowerCase(Locale.ROOT);
            // 영문 단어 경계: "Java" 가 "JavaScript" 에 걸리지 않게
            Pattern p = Pattern.compile("(?<![a-z0-9.])" + Pattern.quote(name) + "(?![a-z0-9])");
            var m = p.matcher(text);
            if (m.find()) {
                found.add(f);
                text = m.replaceAll(" ");
            }
        }
        // 질문에 나온 순서가 아니라 사용 기간이 긴 순으로 (일관된 답)
        return found.stream()
                .sorted((a, b) -> b.skill().months() - a.skill().months())
                .limit(3)
                .collect(Collectors.toList());
    }
}
