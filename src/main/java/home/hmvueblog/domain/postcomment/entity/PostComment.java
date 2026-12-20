package home.hmvueblog.domain.postcomment.entity;

import home.hmvueblog.domain.common.entity.BaseEntity;
import home.hmvueblog.domain.post.entity.Post;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * 게시물 댓글 / 대댓글
 *
 * - parent 가 null 이면 댓글, 값이 있으면 그 댓글의 대댓글 (1단계까지만)
 * - 삭제는 소프트 삭제 (delYn = Y)
 */
@Getter
@Setter
@Entity
@Table(name = "post_comment", schema = "hm-branch")
public class PostComment extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "article_comment_id", nullable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "article_id", nullable = false)
    private Post post;

    /** 부모 댓글 (대댓글일 때만). DB 컬럼: parent_comment_id → docs/sql/post_comment_parent.sql 참고 */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_comment_id")
    private PostComment parent;

    @Column(name = "title")
    private String title;

    @Lob
    @Column(name = "content")
    private String content;

    @Column(name = "status_cd", length = 5)
    private String statusCd;

    /** 댓글 / 대댓글 생성 (작성자·작성일시는 JPA Auditing 이 채움) */
    public static PostComment create(Post post, PostComment parent, String content) {
        PostComment comment = new PostComment();
        comment.post = post;
        comment.parent = parent;
        comment.content = content;
        return comment;
    }

    public boolean isReply() {
        return parent != null;
    }

    public void updateContent(String content) {
        this.content = content;
    }

    public void updatePostComment(String title, String content, String statusCd) {
        this.title = title;
        this.content = content;
        this.statusCd = statusCd;
    }

    public void updateStatusCd(String statusCd) {
        this.statusCd = statusCd;
    }
}
