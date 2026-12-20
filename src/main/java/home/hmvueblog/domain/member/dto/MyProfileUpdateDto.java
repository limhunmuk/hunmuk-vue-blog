package home.hmvueblog.domain.member.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 내 정보 수정 요청 - PUT /api/me
 * (로그인 ID, 이름, 권한은 여기서 바꿀 수 없음)
 */
@Getter
@Setter
public class MyProfileUpdateDto {

    @NotBlank(message = "닉네임을 입력해주세요.")
    @Size(max = 20, message = "닉네임은 20자 이하로 입력해주세요.")
    private String nickName;

    @Pattern(regexp = "^$|^[0-9-]{9,20}$", message = "휴대폰 번호는 숫자와 - 만 입력해주세요.")
    private String phoneNo;

    @Size(max = 50, message = "주소는 50자 이하로 입력해주세요.")
    private String addr;

    @Size(max = 100, message = "상세 주소는 100자 이하로 입력해주세요.")
    private String addrDtl;
}
