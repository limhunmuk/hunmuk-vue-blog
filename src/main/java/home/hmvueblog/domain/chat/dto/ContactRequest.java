package home.hmvueblog.domain.chat.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 챗봇 "문의하기" → 운영자 메일로 전달 */
public record ContactRequest(
        @NotBlank(message = "이름을 입력해주세요.")
        @Size(max = 50, message = "이름은 50자 이내로 입력해주세요.")
        String name,

        @NotBlank(message = "답장 받을 이메일을 입력해주세요.")
        @Email(message = "이메일 형식이 올바르지 않습니다.")
        @Size(max = 100, message = "이메일이 너무 깁니다.")
        String email,

        @NotBlank(message = "문의 내용을 입력해주세요.")
        @Size(max = 2000, message = "문의 내용은 2000자 이내로 입력해주세요.")
        String message,

        /** 어떤 대화 중에 문의했는지 (선택) */
        String conversationId
) {
}
