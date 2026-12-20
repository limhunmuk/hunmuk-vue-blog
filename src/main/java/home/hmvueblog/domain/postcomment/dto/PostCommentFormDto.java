package home.hmvueblog.domain.postcomment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 댓글 등록 / 수정 요청
 *  - 등록: POST /api/post/{postId}/comments  { content, parentId? }
 *  - 수정: PUT  /api/comments/{commentId}     { content }
 */
@Getter
@Setter
public class PostCommentFormDto {

    @NotBlank(message = "댓글 내용을 입력해주세요.")
    @Size(max = 1000, message = "댓글은 1000자 이하로 입력해주세요.")
    private String content;

    /** 대댓글일 때 부모 댓글 ID (일반 댓글이면 비움) */
    private Long parentId;
}
