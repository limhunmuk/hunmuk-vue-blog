package home.hmvueblog.domain.notice;

import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;
import home.hmvueblog.domain.common.enums.YNCode;
import home.hmvueblog.domain.notice.dto.NoticeDetailDto;
import home.hmvueblog.domain.notice.dto.NoticeSearchDto;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;

import static home.hmvueblog.domain.member.entity.QMember.member;
import static home.hmvueblog.domain.notice.entity.QNotice.notice;


@Repository
public class NoticeRepositoryImpl implements NoticeRepositoryCustom {

    private final JPAQueryFactory queryFactory;

    public NoticeRepositoryImpl(EntityManager em) {
        this.queryFactory = new JPAQueryFactory(em);
    }

    @Override
    public Page<NoticeDetailDto> searchNoticeList(NoticeSearchDto condition) {
        Pageable pageable = condition.toPageable();

        List<NoticeDetailDto> list = queryFactory
                .select(Projections.fields(
                        NoticeDetailDto.class,
                        notice.id.as("noticeId"),
                        notice.title,
                        notice.content,
                        notice.viewCnt,
                        notice.likeCnt,
                        notice.regDt,
                        notice.regId,
                        notice.delYn,
                        notice.importantYn,
                        member.id.as("memId"),
                        member.nickName,
                        member.loginId
                ))
                .from(notice)
                .leftJoin(member)
                .on(notice.regId.eq(member.loginId)) // regId = 작성자 로그인ID (JPA Auditing 으로 자동 저장)
                .where(
                    notice.delYn.eq(YNCode.N),
                    titleContains(condition.getTitle()),
                    writerContains(condition.getWriter()),
                    regDtGoe(condition.getStartDate()),
                    regDtLoe(condition.getEndDate())
                )
                .orderBy(notice.importantYn.desc(), notice.regDt.desc())
                .offset(pageable.getOffset())   // 건너뛸 개수 = page * size
                .limit(pageable.getPageSize())  // 가져올 개수 = size
                .fetch();

        // 카운트 쿼리는 필요할 때만 실행 (첫 페이지인데 결과가 size 보다 적거나, 마지막 페이지면 생략)
        JPAQuery<Long> countQuery = queryFactory
                    .select(
                        notice.count()
                    )
                    .from(notice)
                    .leftJoin(member)
                    .on(notice.regId.eq(member.loginId)) // 작성자 검색 조건을 위해 목록과 같은 조인
                    .where(
                        notice.delYn.eq(YNCode.N),
                        titleContains(condition.getTitle()),
                        writerContains(condition.getWriter()),
                        regDtGoe(condition.getStartDate()),
                        regDtLoe(condition.getEndDate())
                    );

        return PageableExecutionUtils.getPage(list, pageable, countQuery::fetchOne);
    }

    @Override
    public NoticeDetailDto searchNoticeDetail(NoticeSearchDto condition) {
        return queryFactory
                .select(Projections.fields(
                        NoticeDetailDto.class,
                        notice.id.as("noticeId"),
                        notice.title,
                        notice.content,
                        notice.viewCnt,
                        notice.likeCnt,
                        notice.regDt,
                        notice.regId,
                        member.id.as("memId"),
                        member.nickName
                ))
                .from(notice)
                .leftJoin(member)
                .on(notice.regId.eq(member.loginId))
                .where(
                        notice.id.eq(condition.getId()),
                        notice.delYn.eq(YNCode.N)
                )
                .fetchOne();
    }

    // ===================== 목록 검색 조건 =====================
    // 값이 비어 있으면 null 을 반환 → QueryDSL where 에서 자동으로 무시됨

    /** 제목 부분 일치 (LIKE %검색어%, 대소문자 무시) */
    private BooleanExpression titleContains(String title) {
        return StringUtils.hasText(title) ? notice.title.containsIgnoreCase(title.trim()) : null;
    }

    /** 작성자 부분 일치: 닉네임 / 로그인ID / 등록자ID 중 하나라도 포함되면 검색 */
    private BooleanExpression writerContains(String writer) {
        if (!StringUtils.hasText(writer)) {
            return null;
        }
        String keyword = writer.trim();
        return member.nickName.containsIgnoreCase(keyword)
                .or(member.loginId.containsIgnoreCase(keyword))
                .or(notice.regId.containsIgnoreCase(keyword)); // 회원과 연결되지 않는 예전 글("system") 대비
    }

    /** 등록일 >= 시작일 00:00:00 */
    private BooleanExpression regDtGoe(LocalDate startDate) {
        return startDate != null ? notice.regDt.goe(startDate.atStartOfDay()) : null;
    }

    /** 등록일 < 종료일 다음날 00:00:00 (종료일 하루 전체 포함) */
    private BooleanExpression regDtLoe(LocalDate endDate) {
        return endDate != null ? notice.regDt.lt(endDate.plusDays(1).atStartOfDay()) : null;
    }
}
