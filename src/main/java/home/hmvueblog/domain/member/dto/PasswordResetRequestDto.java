package home.hmvueblog.domain.member.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/** 비밀번호 재설정 메일 요청 - POST /api/auth/password-reset/request */
@Getter
@Setter
public class PasswordResetRequestDto {

    @NotBlank(message = "이메일을 입력해주세요.")
    @Email(message = "이메일 형식이 올바르지 않습니다.")
    private String email;
}
