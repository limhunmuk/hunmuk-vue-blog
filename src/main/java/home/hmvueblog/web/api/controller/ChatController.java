package home.hmvueblog.web.api.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import home.hmvueblog.domain.chat.AiProviderInfo;
import home.hmvueblog.domain.chat.dto.ChatHistoryItem;
import home.hmvueblog.domain.chat.dto.ChatRequest;
import home.hmvueblog.domain.chat.dto.ContactRequest;
import home.hmvueblog.web.api.service.ChatService;
import home.hmvueblog.web.api.service.ContactService;
import home.hmvueblog.web.config.IpHolder;
import home.hmvueblog.web.util.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

/**
 * AI 챗봇 (로그인 없이 사용 - SecurityConfig permitAll)
 *
 * POST /api/chat/stream   질문 → SSE 로 답변 조각 전송
 *     event 없음(message) : {"t":"답변 조각"}
 *     event: done         : 답변 끝
 *     event: error        : {"message":"..."} (Ollama 꺼짐, Claude API 오류 등)
 * GET  /api/chat/info  지금 쓰는 AI 모델 {provider, model}
 * GET  /api/chat/history?conversationId=  이전 대화
 * POST /api/chat/contact  문의 메일 보내기
 */
@Slf4j
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final ContactService contactService;
    private final ObjectMapper objectMapper;
    private final AiProviderInfo aiProviderInfo;

    @GetMapping("/info")
    public ResponseEntity<Map<String, String>> info() {
        return ResponseEntity.ok(Map.of("provider", aiProviderInfo.label(), "model", aiProviderInfo.model()));
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> stream(@Valid @RequestBody ChatRequest req, HttpServletRequest request) {
        String ip = clientIp(request);
        String loginId = CurrentUser.loginId().orElse(null);

        // 횟수 제한 초과는 여기서 바로 예외 → GlobalExceptionHandler 가 429 JSON 으로 응답
        Flux<String> answer = chatService.stream(req.conversationId(), req.message(), loginId, ip);

        return answer
                .map(token -> ServerSentEvent.builder(json(Map.of("t", token))).build())
                .concatWith(Flux.just(ServerSentEvent.<String>builder("{}").event("done").build()))
                .onErrorResume(e -> {
                    log.warn("챗봇 응답 실패 ({} - 실행 상태/API 키/모델 확인): {}", aiProviderInfo.label(), e.toString());
                    return Flux.just(ServerSentEvent.<String>builder(json(Map.of("message",
                            "지금은 AI 답변을 할 수 없어요. 잠시 후 다시 시도하거나 문의하기를 이용해주세요."))).event("error").build());
                });
    }

    @GetMapping("/history")
    public ResponseEntity<List<ChatHistoryItem>> history(@RequestParam String conversationId) {
        if (!conversationId.matches(ChatRequest.UUID_REGEX)) {
            throw new IllegalArgumentException("대화 ID 형식이 올바르지 않습니다.");
        }
        return ResponseEntity.ok(chatService.history(conversationId));
    }

    @PostMapping("/contact")
    public ResponseEntity<Map<String, Object>> contact(@Valid @RequestBody ContactRequest req, HttpServletRequest request) {
        boolean sent = contactService.send(req, clientIp(request));
        return ResponseEntity.ok(Map.of("sent", sent, "contactEmail", contactService.contactTo()));
    }

    private static String clientIp(HttpServletRequest request) {
        String ip = IpHolder.getIp();
        return ip != null ? ip : request.getRemoteAddr();
    }

    private String json(Map<String, String> value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
