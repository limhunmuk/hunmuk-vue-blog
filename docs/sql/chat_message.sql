-- =====================================================================
-- AI 챗봇 대화 기록
--   - conversation_id : 브라우저가 만든 UUID (로그인 없이도 대화를 묶는 단위, localStorage 에 보관)
--   - login_id        : 로그인 상태로 물어본 경우만
--   - 챗봇 창 하단에 "대화 내용은 서비스 개선을 위해 저장됩니다" 안내 표시
-- =====================================================================

CREATE TABLE IF NOT EXISTS `hm-branch`.chat_message (
    chat_message_id BIGINT       NOT NULL AUTO_INCREMENT,
    conversation_id VARCHAR(36)  NOT NULL COMMENT '대화 ID (UUID)',
    role            VARCHAR(10)  NOT NULL COMMENT 'USER / ASSISTANT',
    content         TEXT         NOT NULL COMMENT '질문 또는 답변',
    login_id        VARCHAR(100) NULL     COMMENT '로그인 사용자 ID (비로그인 NULL)',
    reg_ip          VARCHAR(45)  NULL,
    reg_dt          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (chat_message_id),
    KEY idx_chat_message_conversation (conversation_id, chat_message_id),
    KEY idx_chat_message_reg_dt (reg_dt)
) COMMENT 'AI 챗봇 대화 기록';

-- 롤백
-- DROP TABLE `hm-branch`.chat_message;
