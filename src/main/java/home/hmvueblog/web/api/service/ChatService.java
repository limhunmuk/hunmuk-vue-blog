package home.hmvueblog.web.api.service;

import home.hmvueblog.domain.chat.ChatMessageRepository;
import home.hmvueblog.domain.chat.ChatPromptBuilder;
import home.hmvueblog.domain.chat.ChatRouter;
import home.hmvueblog.domain.chat.dto.ChatHistoryItem;
import home.hmvueblog.domain.chat.entity.ChatMessage;
import home.hmvueblog.web.config.exception.TooManyRequestsException;
import home.hmvueblog.web.util.SlidingWindowRateLimiter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * AI 챗봇 (Spring AI ChatClient → Ollama 또는 Claude, AiProviderInfo 참고)
 *
 * - 시스템 프롬프트: 답변 규칙 + 사이트 안내 + 포트폴리오 전체 (ChatPromptBuilder)
 * - 문맥: 같은 conversationId 의 최근 대화 N개를 DB 에서 꺼내 함께 보냄
 * - 기록: 질문/답변을 chat_message 에 저장 (저장 실패해도 대화는 계속)
 * - 질문 분류(ChatRouter): 목록·연락처·범위 밖 질문은 모델 없이 직접 답함
 * - 남용 방지: IP당 10분 N회(모든 질문), 서버 전체 하루 N회(모델 호출만)
 */
@Slf4j
@Service
public class ChatService {

    private final ChatClient chatClient;
    private final ChatMessageRepository chatMessageRepository;
    private final ChatPromptBuilder promptBuilder;
    private final ChatRouter chatRouter;

    private final SlidingWindowRateLimiter perIpLimiter;
    private final int dailyLimit;
    private final int historySize;

    private volatile LocalDate today = LocalDate.now();
    private final AtomicInteger todayCount = new AtomicInteger();
    private final AtomicLong todayTokens = new AtomicLong();

    public ChatService(ChatClient.Builder chatClientBuilder,
                       ChatMessageRepository chatMessageRepository,
                       ChatPromptBuilder promptBuilder,
                       ChatRouter chatRouter,
                       @Value("${app.chat.per-ip-limit:20}") int perIpLimit,
                       @Value("${app.chat.daily-limit:500}") int dailyLimit,
                       @Value("${app.chat.history-size:10}") int historySize) {
        this.chatClient = chatClientBuilder.build();
        this.chatMessageRepository = chatMessageRepository;
        this.promptBuilder = promptBuilder;
        this.chatRouter = chatRouter;
        this.perIpLimiter = new SlidingWindowRateLimiter(perIpLimit, Duration.ofMinutes(10));
        this.dailyLimit = dailyLimit;
        this.historySize = historySize;
    }

    /**
     * 질문 → 답변을 조각(토큰) 단위로 흘려보냄. 스트림이 끝나면(중간에 끊겨도) 받은 만큼 답변을 저장.
     */
    public Flux<String> stream(String conversationId, String message, String loginId, String ip) {
        checkIpLimit(ip);
        String question = message.trim();

        // 정확해야 하는 질문(목록·연락처·범위 밖)은 모델 없이 서버가 직접 답함 → 하루 모델 사용량에 포함 안 함
        Optional<ChatRouter.Routed> routed = chatRouter.route(question);
        if (routed.isPresent()) {
            log.info("챗봇 직접 답변: {} conversation={}", routed.get().type(), conversationId);
            save(ChatMessage.of(conversationId, ChatMessage.Role.USER, question, loginId, ip));
            save(ChatMessage.of(conversationId, ChatMessage.Role.ASSISTANT, routed.get().answer(), loginId, ip));
            return Flux.just(routed.get().answer());
        }

        checkDailyLimit();
        List<Message> history = loadHistory(conversationId);
        save(ChatMessage.of(conversationId, ChatMessage.Role.USER, question, loginId, ip));

        StringBuilder answer = new StringBuilder();
        return chatClient.prompt()
                .system(promptBuilder.systemPrompt())
                .messages(history)
                .user(question)
                .stream()
                .chatResponse()
                .doOnNext(r -> logUsage(conversationId, r))
                .mapNotNull(ChatService::text)
                .filter(t -> !t.isEmpty())
                .doOnNext(answer::append)
                .doFinally(signal -> {
                    if (!answer.isEmpty()) {
                        save(ChatMessage.of(conversationId, ChatMessage.Role.ASSISTANT, answer.toString(), loginId, ip));
                    }
                });
    }

    /** 챗봇 창을 다시 열었을 때 이전 대화 (최근 50개, 시간순) */
    public List<ChatHistoryItem> history(String conversationId) {
        try {
            List<ChatMessage> recent = new ArrayList<>(
                    chatMessageRepository.findByConversationIdOrderByIdDesc(conversationId, PageRequest.of(0, 50)));
            Collections.reverse(recent);
            return recent.stream().map(ChatHistoryItem::from).toList();
        } catch (Exception e) {
            log.warn("챗봇 대화 기록 조회 실패 (chat_message 테이블 확인): {}", e.getMessage());
            return List.of();
        }
    }

    private List<Message> loadHistory(String conversationId) {
        try {
            List<ChatMessage> recent = new ArrayList<>(
                    chatMessageRepository.findByConversationIdOrderByIdDesc(conversationId, PageRequest.of(0, historySize)));
            Collections.reverse(recent);
            return recent.stream()
                    .map(m -> m.getRole() == ChatMessage.Role.USER
                            ? (Message) new UserMessage(m.getContent())
                            : new AssistantMessage(m.getContent()))
                    .toList();
        } catch (Exception e) {
            log.warn("챗봇 이전 대화 조회 실패 (chat_message 테이블 확인): {}", e.getMessage());
            return List.of();
        }
    }

    private static String text(ChatResponse r) {
        return r.getResult() == null || r.getResult().getOutput() == null ? null : r.getResult().getOutput().getText();
    }

    /** 토큰 사용량 기록 (마지막 조각에만 값이 옴). 오늘 누적도 함께 → 비용 확인용 */
    private void logUsage(String conversationId, ChatResponse r) {
        Usage u = r.getMetadata() == null ? null : r.getMetadata().getUsage();
        if (u == null || u.getTotalTokens() == null || u.getTotalTokens() == 0) {
            return;
        }
        long total = todayTokens.addAndGet(u.getTotalTokens());
        log.info("챗봇 토큰 사용: 입력 {} / 출력 {} (오늘 누적 {}) conversation={}",
                u.getPromptTokens(), u.getCompletionTokens(), total, conversationId);
    }

    private void save(ChatMessage m) {
        try {
            chatMessageRepository.save(m);
        } catch (Exception e) {
            log.warn("챗봇 대화 저장 실패 (chat_message 테이블 확인): {}", e.getMessage());
        }
    }

    private void checkIpLimit(String ip) {
        if (!perIpLimiter.tryAcquire(ip == null ? "unknown" : ip)) {
            throw new TooManyRequestsException("질문이 너무 많아요. 10분 뒤에 다시 시도하거나 문의하기를 이용해주세요.");
        }
    }

    private void checkDailyLimit() {        LocalDate now = LocalDate.now();
        if (!now.equals(today)) {
            synchronized (this) {
                if (!now.equals(today)) {
                    today = now;
                    todayCount.set(0);
                    todayTokens.set(0);
                }
            }
        }
        if (todayCount.incrementAndGet() > dailyLimit) {
            throw new TooManyRequestsException("오늘 챗봇 사용량이 모두 소진됐어요. 문의하기로 남겨주시면 직접 답변드릴게요.");
        }
    }
}
