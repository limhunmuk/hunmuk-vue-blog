package home.hmvueblog.domain.post;

import home.hmvueblog.domain.common.enums.YNCode;
import home.hmvueblog.domain.post.entity.Post;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.querydsl.QuerydslPredicateExecutor;
import org.springframework.data.repository.query.Param;

public interface PostRepository extends JpaRepository<Post, Long>,
                                            QuerydslPredicateExecutor<Post>, PostRepositoryCustom {

    /**
     * 조회수 1 증가
     * DB 에서 직접 +1 하므로 여러 명이 동시에 조회해도 누락되지 않음
     */
    @Modifying(clearAutomatically = true)
    @Query("update Post p set p.viewCnt = coalesce(p.viewCnt, 0) + 1 where p.id = :id")
    int increaseViewCnt(@Param("id") Long id);

    /** 작성자별 게시글 수 (삭제 제외) */
    @Query("select count(p) from Post p where p.regId = :regId and p.delYn = :delYn")
    long countByRegIdAndDelYn(@Param("regId") String regId, @Param("delYn") YNCode delYn);

    /** 작성자별 받은 조회수 합계 (삭제 제외) */
    @Query("select coalesce(sum(p.viewCnt), 0) from Post p where p.regId = :regId and p.delYn = :delYn")
    long sumViewCntByRegIdAndDelYn(@Param("regId") String regId, @Param("delYn") YNCode delYn);

    default long countActiveByRegId(String regId) {
        return countByRegIdAndDelYn(regId, YNCode.N);
    }

    default long sumViewCntByRegId(String regId) {
        return sumViewCntByRegIdAndDelYn(regId, YNCode.N);
    }
}
