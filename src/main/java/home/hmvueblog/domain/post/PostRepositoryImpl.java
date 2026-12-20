package home.hmvueblog.domain.post;

import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;
import home.hmvueblog.domain.common.enums.YNCode;
import home.hmvueblog.domain.post.dto.PostDetailDto;
import home.hmvueblog.domain.post.dto.PostSearchDto;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;

import static home.hmvueblog.domain.member.entity.QMember.member;
import static home.hmvueblog.domain.post.entity.QPost.post;

@Repository
public class PostRepositoryImpl implements PostRepositoryCustom {

    private final JPAQueryFactory queryFactory;

    public PostRepositoryImpl(EntityManager em) {
        this.queryFactory = new JPAQueryFactory(em);
    }


    /**
     * 게시물 목록 조회
     * @param condition
     * @return
     */
    @Override
    public Page<PostDetailDto> searchPostList(PostSearchDto condition) {
        Pageable pageable = condition.toPageable();

        List<PostDetailDto> list = queryFactory
                .select(Projections.fields(
                        PostDetailDto.class,
                        post.id.as("postId"),
                        post.title,
                        post.content,
                        post.viewCnt,
                        post.likeCnt,
                        post.regDt,
                        post.regId,
                        member.id.as("memId"),
                        member.loginId,
                        member.nickName
                ))
                .from(post)
                .leftJoin(member)
                .on(post.regId.eq(member.loginId)) // regId = 작성자 로그인ID (JPA Auditing 으로 자동 저장)
                .where(
                    post.delYn.eq(YNCode.N),
                    titleContains(condition.getTitle()),
                    writerContains(condition.getWriter()),
                    regDtGoe(condition.getStartDate()),
                    regDtLoe(condition.getEndDate()),
                    regIdEq(condition.getRegId())
                )
                .orderBy(post.id.desc()) // 최신 글이 위로
                .offset(pageable.getOffset())   // 건너뛸 개수 = page * size
                .limit(pageable.getPageSize())  // 가져올 개수 = size
                .fetch();

        // 카운트 쿼리는 필요할 때만 실행 (첫 페이지인데 결과가 size 보다 적거나, 마지막 페이지면 생략)
        JPAQuery<Long> countQuery = queryFactory
                    .select(
                        post.count()
                    )
                    .from(post)
                    .leftJoin(member)
                    .on(post.regId.eq(member.loginId)) // 작성자 검색 조건을 위해 목록과 같은 조인
                    .where(
                        post.delYn.eq(YNCode.N),
                        titleContains(condition.getTitle()),
                        writerContains(condition.getWriter()),
                        regDtGoe(condition.getStartDate()),
                        regDtLoe(condition.getEndDate()),
                        regIdEq(condition.getRegId())
                    );

        return PageableExecutionUtils.getPage(list, pageable, countQuery::fetchOne);
    }

    /**
     * 게시물 상세 조회
     * @param condition
     * @return
     */
    @Override
    public PostDetailDto searchPostDetail(PostSearchDto condition) {
        return queryFactory
                .select(Projections.fields(
                        PostDetailDto.class,
                        post.id.as("postId"),
                        post.title,
                        post.content,
                        post.viewCnt,
                        post.likeCnt,
                        post.regDt,
                        post.regId,
                        post.modDt,
                        member.id.as("memId"),
                        member.loginId,
                        member.nickName
                ))
                .from(post)
                .leftJoin(member)
                .on(post.regId.eq(member.loginId))
                .where(
                        post.id.eq(condition.getId()),
                        post.delYn.eq(YNCode.N)
                )
                .fetchOne();
    }

    // ===================== 목록 검색 조건 =====================
    // 값이 비어 있으면 null 을 반환 → QueryDSL where 에서 자동으로 무시됨

    /** 제목 부분 일치 (LIKE %검색어%, 대소문자 무시) */
    private BooleanExpression titleContains(String title) {
        return StringUtils.hasText(title) ? post.title.containsIgnoreCase(title.trim()) : null;
    }

    /** 작성자 부분 일치: 닉네임 / 로그인ID / 등록자ID 중 하나라도 포함되면 검색 */
    private BooleanExpression writerContains(String writer) {
        if (!StringUtils.hasText(writer)) {
            return null;
        }
        String keyword = writer.trim();
        return member.nickName.containsIgnoreCase(keyword)
                .or(member.loginId.containsIgnoreCase(keyword))
                .or(post.regId.containsIgnoreCase(keyword)); // 회원과 연결되지 않는 예전 글("system") 대비
    }

    /** 작성자 정확 일치 (프로필 '내 게시물' 용, 서버에서 로그인 ID 로 설정) */
    private BooleanExpression regIdEq(String regId) {
        return StringUtils.hasText(regId) ? post.regId.eq(regId) : null;
    }

    /** 등록일 >= 시작일 00:00:00 */
    private BooleanExpression regDtGoe(LocalDate startDate) {
        return startDate != null ? post.regDt.goe(startDate.atStartOfDay()) : null;
    }

    /** 등록일 < 종료일 다음날 00:00:00 (종료일 하루 전체 포함) */
    private BooleanExpression regDtLoe(LocalDate endDate) {
        return endDate != null ? post.regDt.lt(endDate.plusDays(1).atStartOfDay()) : null;
    }
}
