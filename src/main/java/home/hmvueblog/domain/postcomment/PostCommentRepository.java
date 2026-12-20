package home.hmvueblog.domain.postcomment;

import home.hmvueblog.domain.common.enums.YNCode;
import home.hmvueblog.domain.postcomment.entity.PostComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.querydsl.QuerydslPredicateExecutor;
import org.springframework.data.repository.query.Param;

public interface PostCommentRepository extends JpaRepository<PostComment, Long>,
                                            QuerydslPredicateExecutor<PostComment>, PostCommentRepositoryCustom {

    Integer countByPostId(Long id);

    @Query("select count(c) from PostComment c where c.post.id = :postId and c.delYn = :delYn")
    long countByPostIdAndDelYn(@Param("postId") Long postId, @Param("delYn") YNCode delYn);

    /** 게시물 목록/상세에 보여줄 댓글 수 (삭제 제외) */
    default int countActiveByPostId(Long postId) {
        return (int) countByPostIdAndDelYn(postId, YNCode.N);
    }
}
