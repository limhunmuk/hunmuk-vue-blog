package home.hmvueblog.domain.chat.dto;

import home.hmvueblog.domain.chat.entity.ChatMessage;

import java.time.LocalDateTime;

/** 챗봇 창을 다시 열었을 때 보여줄 이전 대화 */
public record ChatHistoryItem(String role, String content, LocalDateTime createdAt) {

    public static ChatHistoryItem from(ChatMessage m) {
        return new ChatHistoryItem(m.getRole().name().toLowerCase(), m.getContent(), m.getRegDt());
    }
}
