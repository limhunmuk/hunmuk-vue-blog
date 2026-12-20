package home.hmvueblog.web.api.service;

import home.hmvueblog.domain.common.enums.YNCode;
import home.hmvueblog.domain.post.PostRepository;
import home.hmvueblog.domain.post.entity.Post;
import home.hmvueblog.domain.postcomment.PostCommentRepository;
import home.hmvueblog.domain.postcomment.dto.PostCommentDetailDto;
import home.hmvueblog.domain.postcomment.dto.PostCommentFormDto;
import home.hmvueblog.domain.postcomment.entity.PostComment;
import home.hmvueblog.web.config.exception.NotFoundException;
import home.hmvueblog.web.util.CurrentUser;
import home.hmvueblog.web.util.EmailMasker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 게시물 댓글 / 대댓글
 *
 * 규칙
 *  - 대댓글은 1단계까지만. 대댓글에 답글을 달면 원래 댓글(최상위) 아래에 붙인다.
 *  - 수정/삭제는 작성자 본인 또는 관리자만.
 *  - 삭제는 소프트 삭제. 목록에서
 *      · 대댓글이 남아 있는 댓글 → "삭제된 댓글입니다" 로 자리만 표시
 *      · 대댓글이 없는 댓글 / 삭제된 대댓글 → 목록에서 제외
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostCommentService {

    private final PostCommentRepository commentRepository;
    private final PostRepository postRepository;

    /** 댓글 트리 조회 */
    public List<PostCommentDetailDto> getComments(Long postId) {
        findActivePost(postId);

        List<PostCommentDetailDto> all = commentRepository.findAllByPostIdWithWriter(postId);

        // 작성자 이메일은 가려서 내려주고, 본인 여부는 서버에서 판단
        String me = CurrentUser.loginId().orElse(null);
        for (PostCommentDetailDto c : all) {
            c.setWriterEmail(EmailMasker.mask(c.getRegId()));
            c.setMine(me != null && me.equals(c.getRegId()));
        }

        // 1) 최상위 댓글을 작성 순으로 담고
        Map<Long, PostCommentDetailDto> roots = new LinkedHashMap<>();
        for (PostCommentDetailDto c : all) {
            if (c.getParentId() == null) {
                roots.put(c.getCommentId(), c);
            }
        }
        // 2) 삭제되지 않은 대댓글을 부모 아래에 붙임
        for (PostCommentDetailDto c : all) {
            if (c.getParentId() != null && c.getDelYn() != YNCode.Y) {
                PostCommentDetailDto parent = roots.get(c.getParentId());
                if (parent != null) {
                    parent.getReplies().add(c);
                }
            }
        }
        // 3) 삭제된 댓글: 대댓글이 있으면 내용을 가리고 남기고, 없으면 제외
        List<PostCommentDetailDto> result = new ArrayList<>();
        for (PostCommentDetailDto c : roots.values()) {
            if (c.getDelYn() == YNCode.Y) {
                if (c.getReplies().isEmpty()) {
                    continue;
                }
                maskDeleted(c);
            }
            result.add(c);
        }
        return result;
    }

    /** 댓글 / 대댓글 등록 → 새 댓글 ID */
    @Transactional
    public Long create(Long postId, PostCommentFormDto form) {
        CurrentUser.requireLoginId();
        Post post = findActivePost(postId);

        PostComment parent = null;
        if (form.getParentId() != null) {
            parent = findActiveComment(form.getParentId());
            if (!parent.getPost().getId().equals(postId)) {
                throw new IllegalArgumentException("다른 게시물의 댓글에는 답글을 달 수 없습니다.");
            }
            // 대댓글은 1단계까지만: 대댓글에 답글을 달면 최상위 댓글 아래로
            if (parent.isReply()) {
                parent = parent.getParent();
            }
        }

        PostComment comment = PostComment.create(post, parent, form.getContent().trim());
        return commentRepository.save(comment).getId();
    }

    /** 댓글 수정 (작성자 본인 또는 관리자) */
    @Transactional
    public void update(Long commentId, PostCommentFormDto form) {
        PostComment comment = findActiveComment(commentId);
        CurrentUser.checkOwnerOrAdmin(comment.getRegId());
        comment.updateContent(form.getContent().trim());
    }

    /** 댓글 삭제 (작성자 본인 또는 관리자, 소프트 삭제) */
    @Transactional
    public void delete(Long commentId) {
        PostComment comment = findActiveComment(commentId);
        CurrentUser.checkOwnerOrAdmin(comment.getRegId());
        comment.markDeleted();
    }

    private Post findActivePost(Long postId) {
        return postRepository.findById(postId)
                .filter(p -> p.getDelYn() != YNCode.Y)
                .orElseThrow(() -> new NotFoundException("게시물이 존재하지 않습니다."));
    }

    private PostComment findActiveComment(Long commentId) {
        return commentRepository.findById(commentId)
                .filter(c -> c.getDelYn() != YNCode.Y)
                .orElseThrow(() -> new NotFoundException("댓글이 존재하지 않습니다."));
    }

    private static void maskDeleted(PostCommentDetailDto c) {
        c.setDeleted(true);
        c.setContent(null);
        c.setRegId(null);
        c.setWriterEmail(null);
        c.setNickName(null);
        c.setMine(false);
    }
}
