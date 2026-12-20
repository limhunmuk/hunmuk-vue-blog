package home.hmvueblog.domain.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 챗봇 질문 */
public record ChatRequest(
        @NotBlank(message = "대화 ID가 없습니다.")
        @Pattern(regexp = ChatRequest.UUID_REGEX, message = "대화 ID 형식이 올바르지 않습니다.")
        String conversationId,

        @NotBlank(message = "질문을 입력해주세요.")
        @Size(max = 500, message = "질문은 500자 이내로 입력해주세요.")
        String message
) {
    public static final String UUID_REGEX = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$";
}
