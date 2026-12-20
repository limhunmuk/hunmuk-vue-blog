package home.hmvueblog.domain.notice;

import home.hmvueblog.domain.notice.entity.Notice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.querydsl.QuerydslPredicateExecutor;
import org.springframework.data.repository.query.Param;

public interface NoticeRepository extends JpaRepository<Notice, Long>,
                                            QuerydslPredicateExecutor<Notice>, NoticeRepositoryCustom {

    /**
     * 조회수 1 증가
     * DB 에서 직접 +1 하므로 여러 명이 동시에 조회해도 누락되지 않음
     * (엔티티를 읽어서 +1 후 저장하면 동시 요청 시 값이 덮어써질 수 있음)
     */
    @Modifying(clearAutomatically = true)
    @Query("update Notice n set n.viewCnt = coalesce(n.viewCnt, 0) + 1 where n.id = :id")
    int increaseViewCnt(@Param("id") Long id);
}
