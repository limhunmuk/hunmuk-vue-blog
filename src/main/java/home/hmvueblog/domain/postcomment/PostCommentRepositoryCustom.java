package home.hmvueblog.domain.postcomment;

import home.hmvueblog.domain.postcomment.dto.PostCommentDetailDto;

import java.util.List;

public interface PostCommentRepositoryCustom {

    /** 게시물의 모든 댓글/대댓글 (삭제 포함, 작성 순). 트리 구성은 서비스에서 */
    List<PostCommentDetailDto> findAllByPostIdWithWriter(Long postId);
}
