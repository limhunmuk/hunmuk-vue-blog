package home.hmvueblog.domain.chat;

import home.hmvueblog.domain.chat.entity.ChatMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    /** 최근 메시지부터 (호출하는 쪽에서 시간순으로 뒤집어 사용) */
    List<ChatMessage> findByConversationIdOrderByIdDesc(String conversationId, Pageable pageable);
}
