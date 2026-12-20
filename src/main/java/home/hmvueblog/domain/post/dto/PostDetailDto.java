package home.hmvueblog.domain.post.dto;

import home.hmvueblog.domain.common.enums.StatusCode;
import home.hmvueblog.domain.common.enums.YNCode;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PostDetailDto {

    private Long postId;
    private String title;
    private String content;

    private StatusCode statusCd;
    private Integer viewCnt;
    private Integer likeCnt;

    private LocalDateTime regDt;
    /** 작성자 로그인 ID(이메일) - 서버 내부용, 응답에는 넣지 않음 (이메일 노출 방지) */
    @JsonIgnore
    private String regId;
    private LocalDateTime modDt;
    @JsonIgnore
    private String modId;

    private YNCode delYn;

    private Long memId;
    @JsonIgnore
    private String loginId;
    private String writerEmail;  // 일부를 가린 작성자 이메일 (예: lim******@gmail.com)
    private boolean liked;       // 로그인 사용자가 좋아요를 눌렀는지
    private boolean mine;        // 로그인 사용자가 쓴 글인지 (수정/삭제 버튼용)
    private String nickName;

    private Integer commentCnt;

}
