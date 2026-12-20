# hunmuk-vue-blog

백엔드 개발자 **임훈묵**의 포트폴리오 겸 블로그입니다.
Spring Boot 3 + Vue 3로 직접 설계하고 구현했으며, 사이트 자체가 하나의 작업물입니다.

- **소개 / 프로젝트**: 경력 12년 이상, 프로젝트 이력과 기술 스택 (프로젝트 이력에서 사용 기간을 계산해 보여줌)
- **새소식**: 관리자 공지
- **묻고답하기**: 회원 Q&A (댓글·대댓글, 좋아요)

## 기술 스택

| 영역 | 사용 기술 |
|---|---|
| Backend | Java 17, Spring Boot 3.5, Spring Security, Spring Data JPA, QueryDSL, JdbcTemplate |
| Auth | JWT (Access / Refresh), BCrypt, 비밀번호 재설정 1회용 토큰 |
| DB | MySQL 8 |
| Frontend | Vue 3 (`<script setup>` + TypeScript), Pinia, Vue Router, Axios, Vite |
| 외부 연동 | Open-Meteo (날씨), SMTP (메일) |
| Test | JUnit 5, AssertJ |

## 아키텍처

```mermaid
flowchart LR
    subgraph Browser
        V[Vue 3 SPA<br/>Pinia · Router · Axios]
    end

    subgraph Server["Spring Boot"]
        F[Security Filter Chain<br/>JWT 인증 · 권한]
        C[REST Controllers<br/>/api/**]
        S[Services]
        R[(JPA · QueryDSL<br/>JdbcTemplate)]
        P[portfolio.json]
        WC[Weather Cache<br/>10분 · 위치별]
    end

    DB[(MySQL)]
    OM[Open-Meteo API]
    SMTP[SMTP]

    V -- "/api (Vite proxy)" --> F --> C --> S
    S --> R --> DB
    S --> P
    S --> WC --> OM
    S -. 비밀번호 재설정 메일 .-> SMTP
```

## 설계하며 결정한 것들

실제 운영을 가정하고, 기능마다 "왜 이렇게 했는지"를 남겼습니다.

### 인증 · 보안
- **JWT Access + Refresh**: Access 만료(401) 시 프론트 Axios 인터셉터가 Refresh로 재발급 후 원래 요청을 재시도합니다. 재발급 때 권한(role)은 토큰이 아니라 DB에서 다시 읽습니다.
- **서버에서 권한 판단**: 화면 라우터 가드는 편의 기능일 뿐, 실제 검증은 `SecurityConfig`와 서비스(`CurrentUser.checkOwnerOrAdmin`)에서 합니다. 일반 회원이 다른 회원 정보를 수정할 수 있던 경로(IDOR)도 관리자 전용으로 막았습니다.
- **작성자 이메일 마스킹**: 공개 API 응답에서 작성자 이메일 원문을 빼고 `lim******@gmail.com` 형태만 내려줍니다. "내 글인지"는 서버가 계산한 `mine` 값으로 판단하므로 브라우저에 원문이 필요 없습니다.
- **비밀번호 찾기**
  - 가입 여부와 관계없이 같은 응답을 주고 메일은 별도 스레드에서 보내서, 응답 내용이나 시간으로 가입된 이메일을 알아낼 수 없게 했습니다.
  - 재설정 토큰은 로그인 토큰과 **다른 키**로 서명하고, 현재 비밀번호 해시의 지문을 담아서 비밀번호가 바뀌면 같은 링크를 다시 쓸 수 없습니다(별도 테이블 없이 1회용).
  - 같은 이메일은 1분에 한 번만 요청할 수 있습니다.
- **XSS**: 사용자 글은 `v-html` 대신 텍스트로 출력합니다.
- **비밀값은 코드 밖에**: JWT 서명 키, 메일 계정은 환경변수로 주입합니다.

### 데이터
- **소프트 삭제**: 글·댓글은 `del_yn`으로 표시만 하고, 답글이 달린 댓글은 "삭제된 댓글입니다"로 남겨 대화 흐름을 유지합니다.
- **작성자 자동 기록**: JPA Auditing(`AuditorAware`)으로 등록자·수정자를 로그인 사용자로 채웁니다. 클라이언트가 보낸 작성자 값은 믿지 않습니다.
- **조회수 · 좋아요 수는 DB에서 직접 증감** (`UPDATE ... SET cnt = cnt + 1`): 동시에 여러 요청이 와도 누락되지 않습니다.
- **좋아요 중복 방지**: `(글 ID, 회원 ID)` 유니크 키와 `INSERT IGNORE`의 영향받은 행 수로 판단해서, 같은 사람이 동시에 두 번 눌러도 한 번만 올라갑니다.
- **검색 · 페이징**: QueryDSL 동적 조건(기간·작성자·제목) + offset/limit, 카운트 쿼리는 필요할 때만 실행(`PageableExecutionUtils`).

### 외부 연동
- **날씨는 서버를 거쳐 호출**: 브라우저가 외부 API를 직접 부르지 않습니다. 좌표를 소수 2자리(약 1km)로 반올림해 위치별로 10분 캐시하고, 외부 API 장애 시 마지막 값을 보여줍니다. 정확한 사용자 위치는 외부로 나가지 않습니다.

### AI 챗봇
- Spring AI `ChatClient` 하나로 작성하고, 모델은 `AI_PROVIDER` 설정으로 고릅니다. 개발은 무료인 로컬 LLM(Ollama), 배포는 답변 품질이 좋고 GPU 서버가 필요 없는 Claude를 씁니다. 서비스 코드는 모델과 무관합니다.
- 근거 자료는 portfolio.json으로 한정하고, 자료에 없는 내용은 지어내지 말고 문의하기로 안내하도록 지시합니다.
- **정확해야 하는 질문은 모델에 맡기지 않습니다.** 7~8B 로컬 모델로 시험해 보니 목록 질문에서 항목을 빠뜨리거나 섞고, 메일 주소를 틀리게 쓰고, 거절해야 할 코드 요청에 코드를 써 줬습니다. 그래서 질문 분류기(`ChatRouter`)가 기술 스택·기술별/역할별 프로젝트·연락처·범위 밖 요청을 portfolio.json에서 직접 답하고, 나머지 자유 질문만 모델로 보냅니다(`ChatRouterTest`). 직접 답변은 빠르고 모델 사용량에도 포함되지 않습니다.
- 공개 기능이라 IP당·하루 질문 수를 제한하고, 답변 길이 상한(`max-tokens`)으로 질문 1건당 비용 상한을 둡니다. 응답마다 토큰 사용량과 오늘 누적을 로그로 남깁니다.

### 포트폴리오 데이터
- `src/main/resources/portfolio/portfolio.json` 한 곳에서 관리합니다. 화면(홈·소개·프로젝트)과 앞으로 붙일 프로필 챗봇이 같은 데이터를 근거로 씁니다.
- 기술 스택은 "숙련도 85%" 같은 주관적 숫자 대신, **프로젝트 이력에서 계산한 실제 사용 기간**(겹치는 기간은 한 번만)과 프로젝트 수로 보여줍니다. 계산 로직은 단위 테스트로 검증합니다(`PortfolioServiceTest`).

## 실행 방법

### 요구 사항
- JDK 17+, Node.js 20+, MySQL 8

### 백엔드
```bash
# DB 접속 정보는 src/main/resources/application.yml (datasource)
./gradlew bootRun
```

| 환경변수 | 설명 | 기본값 |
|---|---|---|
| `JWT_SECRET` | JWT 서명 키 (Base64). **운영에서는 반드시 새 값** (`openssl rand -base64 64`) | 개발용 값 |
| `MAIL_ENABLED` | 비밀번호 재설정 메일 발송 | `false` (콘솔에 링크 출력) |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | SMTP 계정 (Gmail은 앱 비밀번호) | - |
| `RESET_DEV_LINK` | 메일이 꺼져 있을 때 재설정 링크를 화면에 표시 (**개발 전용**) | `true` |
| `APP_FRONT_URL` | 메일 속 링크의 프론트 주소 | `http://localhost:5173` |
| `AI_PROVIDER` | 챗봇 모델: `ollama`(로컬, 개발용) / `anthropic`(Claude, 배포용) | `ollama` |
| `ANTHROPIC_API_KEY` / `ANTHROPIC_MODEL` | Claude API 키 / 모델 | - / `claude-haiku-5-5` |
| `OLLAMA_BASE_URL` / `OLLAMA_MODEL` | Ollama 주소 / 모델 | `http://localhost:11434` / `exaone3.5:7.8b` |

DB 스키마 변경분은 `docs/sql/`에 있습니다.

### 프론트엔드
```bash
cd front
npm install
npm run dev   # http://localhost:5173 (/api 는 localhost:8080 으로 프록시)
```

### 테스트
```bash
./gradlew test
```

## 앞으로 할 것
- [ ] GitHub 연동 위젯 (최근 활동, 대표 레포)
- [ ] 배포 + GitHub Actions CI/CD
- [ ] 시스템 상태 패널 (Actuator health, 빌드 버전·배포 시각)
- [x] 프로필 챗봇 (portfolio.json 근거 답변, SSE 스트리밍, IP·일일 사용량 제한, 토큰 사용량 로그)
- [ ] 챗봇 근거 자료에 블로그 글 추가 (글이 늘면 임베딩 검색으로 전환)
- [ ] 소셜 로그인 (OAuth2)
