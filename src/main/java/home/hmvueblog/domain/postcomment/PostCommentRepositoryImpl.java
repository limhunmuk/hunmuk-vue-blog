package home.hmvueblog.domain.postcomment;

import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import home.hmvueblog.domain.postcomment.dto.PostCommentDetailDto;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;

import java.util.List;

import static home.hmvueblog.domain.member.entity.QMember.member;
import static home.hmvueblog.domain.postcomment.entity.QPostComment.postComment;


@Repository
public class PostCommentRepositoryImpl implements PostCommentRepositoryCustom {

    private final JPAQueryFactory queryFactory;

    public PostCommentRepositoryImpl(EntityManager em) {
        this.queryFactory = new JPAQueryFactory(em);
    }

    @Override
    public List<PostCommentDetailDto> findAllByPostIdWithWriter(Long postId) {
        return queryFactory
                .select(Projections.fields(
                        PostCommentDetailDto.class,
                        postComment.id.as("commentId"),
                        postComment.post.id.as("postId"),
                        postComment.parent.id.as("parentId"),
                        postComment.content,
                        postComment.delYn,
                        postComment.regId,
                        postComment.regDt,
                        postComment.modDt,
                        member.nickName
                ))
                .from(postComment)
                .leftJoin(member)
                .on(postComment.regId.eq(member.loginId)) // regId = 작성자 로그인ID
                .where(postComment.post.id.eq(postId))
                .orderBy(postComment.id.asc()) // 작성 순
                .fetch();
    }
}
