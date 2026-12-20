package home.hmvueblog.domain.chat;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 지금 어떤 AI 모델로 답하는지 (AI_PROVIDER 환경변수 → spring.ai.model.chat)
 *   ollama    : 로컬 LLM (개발용, 무료)
 *   anthropic : Claude API (배포용, ANTHROPIC_API_KEY 필요)
 * Spring AI 가 spring.ai.model.chat 값에 맞는 ChatModel 하나만 만들기 때문에 ChatService 코드는 그대로다.
 */
@Slf4j
@Component
public class AiProviderInfo {

    private final String provider;
    private final String model;

    public AiProviderInfo(@Value("${spring.ai.model.chat:ollama}") String provider,
                          @Value("${spring.ai.ollama.chat.options.model:}") String ollamaModel,
                          @Value("${spring.ai.anthropic.chat.options.model:}") String claudeModel,
                          @Value("${spring.ai.anthropic.api-key:}") String claudeKey) {
        this.provider = provider;
        this.model = isClaude() ? claudeModel : ollamaModel;
        if (isClaude() && claudeKey.isBlank()) {
            log.error("AI_PROVIDER=anthropic 인데 ANTHROPIC_API_KEY 가 비어 있습니다. 챗봇 답변이 실패합니다.");
        }
        log.info("AI 챗봇 모델: {} / {}", label(), model);
    }

    public boolean isClaude() {
        return "anthropic".equalsIgnoreCase(provider);
    }

    /** 화면/프롬프트 표시용 이름 */
    public String label() {
        return isClaude() ? "Claude" : "Ollama(로컬 LLM)";
    }

    public String model() {
        return model;
    }
}
