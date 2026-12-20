package home.hmvueblog.domain.member.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 새 비밀번호 설정 - POST /api/auth/password-reset/confirm */
@Getter
@Setter
public class PasswordResetConfirmDto {

    @NotBlank(message = "재설정 링크가 올바르지 않습니다.")
    private String token;

    @NotBlank(message = "새 비밀번호를 입력해주세요.")
    @Size(min = 8, max = 64, message = "새 비밀번호는 8자 이상 64자 이하로 입력해주세요.")
    private String newPassword;

    @NotBlank(message = "새 비밀번호 확인을 입력해주세요.")
    private String confirmPassword;
}
