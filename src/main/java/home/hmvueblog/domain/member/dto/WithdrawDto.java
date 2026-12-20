package home.hmvueblog.domain.member.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * 회원 탈퇴 요청 - DELETE /api/me (본인 확인용 비밀번호)
 */
@Getter
@Setter
public class WithdrawDto {

    @NotBlank(message = "비밀번호를 입력해주세요.")
    private String password;
}
