package home.hmvueblog.domain.notice.dto;

import home.hmvueblog.domain.common.enums.YNCode;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
@Data
public class NoticeDetailDto {

    private Long noticeId;

    private String title;
    private String content;

    private Integer viewCnt;
    private Integer likeCnt;

    private LocalDateTime regDt;
    /** 작성자 로그인 ID(이메일) - 서버 내부용, 응답에는 넣지 않음 (이메일 노출 방지) */
    @JsonIgnore
    private String regId;

    private Long memId;
    @JsonIgnore
    private String loginId;
    private String writerEmail;
    private boolean liked;       // 로그인 사용자가 좋아요를 눌렀는지  // 일부를 가린 작성자 이메일 (예: lim******@gmail.com)
    private String nickName;

    private YNCode importantYn;

}
