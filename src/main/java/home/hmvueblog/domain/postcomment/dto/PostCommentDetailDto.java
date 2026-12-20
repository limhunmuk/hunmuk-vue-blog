package home.hmvueblog.domain.postcomment.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import home.hmvueblog.domain.common.enums.YNCode;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 댓글 응답 (GET /api/post/{postId}/comments)
 *
 * 댓글 목록은 [댓글 + 그 아래 replies(대댓글)] 형태의 트리로 내려간다.
 * 삭제된 댓글은 content 를 비우고 deleted = true 로 내려간다. (대댓글이 남아 있을 때만 표시)
 */
@Data
public class PostCommentDetailDto {

    private Long commentId;
    private Long postId;
    private Long parentId;       // 대댓글이면 부모 댓글 ID

    private String content;
    private boolean deleted;

    /** 작성자 로그인 ID(이메일) - 서버 내부용, 응답에는 넣지 않음 (이메일 노출 방지) */
    @JsonIgnore
    private String regId;
    private String writerEmail;  // 일부를 가린 작성자 이메일 (예: lim******@gmail.com)
    private String nickName;     // 작성자 닉네임
    private boolean mine;        // 로그인 사용자가 쓴 댓글인지 (수정/삭제 버튼, '나' 표시용)
    private LocalDateTime regDt;
    private LocalDateTime modDt;

    private List<PostCommentDetailDto> replies = new ArrayList<>();

    /** QueryDSL 조회용 (응답에는 deleted 로 변환되어 나감) */
    @JsonIgnore
    private YNCode delYn;
}
