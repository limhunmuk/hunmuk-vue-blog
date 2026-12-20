package home.hmvueblog.domain.chat.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * AI 챗봇 대화 기록 (docs/sql/chat_message.sql)
 * conversationId: 브라우저가 만든 UUID (로그인 없이도 대화를 이어가고, 기록을 묶는 단위)
 */
@Getter
@Entity
@Table(name = "chat_message", schema = "hm-branch")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ChatMessage {

    public enum Role { USER, ASSISTANT }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "chat_message_id")
    private Long id;

    @Column(name = "conversation_id", nullable = false, length = 36)
    private String conversationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 10)
    private Role role;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    /** 로그인한 상태로 물어본 경우만 (비로그인은 null) */
    @Column(name = "login_id", length = 100)
    private String loginId;

    @Column(name = "reg_ip", length = 45)
    private String regIp;

    @Column(name = "reg_dt", nullable = false)
    private LocalDateTime regDt;

    public static ChatMessage of(String conversationId, Role role, String content, String loginId, String ip) {
        ChatMessage m = new ChatMessage();
        m.conversationId = conversationId;
        m.role = role;
        m.content = content;
        m.loginId = loginId;
        m.regIp = ip;
        m.regDt = LocalDateTime.now();
        return m;
    }
}
