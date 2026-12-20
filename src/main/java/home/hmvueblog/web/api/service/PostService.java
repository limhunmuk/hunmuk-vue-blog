package home.hmvueblog.web.api.service;

import home.hmvueblog.domain.post.PostRepository;
import home.hmvueblog.domain.post.dto.PostDetailDto;
import home.hmvueblog.domain.post.dto.PostFormDto;
import home.hmvueblog.domain.post.dto.PostSearchDto;
import home.hmvueblog.domain.post.entity.Post;
import home.hmvueblog.domain.postcomment.PostCommentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import home.hmvueblog.domain.common.enums.YNCode;
import home.hmvueblog.web.config.exception.NotFoundException;
import home.hmvueblog.web.util.CurrentUser;
import home.hmvueblog.web.util.EmailMasker;

@Service
@RequiredArgsConstructor
public class PostService {

    private final PostRepository postRepository;
    private final PostCommentRepository postCommentRepository;

    /**
     * 게시물 목록 조회
     * @param condition
     * @return
     */
    public Page<?> searchPostList(PostSearchDto condition){

        Page<PostDetailDto> postList = postRepository.searchPostList(condition);

        String me = CurrentUser.loginId().orElse(null);
        postList.forEach(post -> {
            post.setCommentCnt(postCommentRepository.countActiveByPostId(post.getPostId()));
            applyWriterInfo(post, me);
        });

        return postList;
    }

    /**
     * 게시물 상세 조회
     * @param condition
     * @return
     */
    public PostDetailDto searchPostDetail(PostSearchDto condition){

        PostDetailDto postDetail = postRepository.searchPostDetail(condition);
        if (postDetail != null) {
            postDetail.setCommentCnt(postCommentRepository.countActiveByPostId(postDetail.getPostId()));
            applyWriterInfo(postDetail, CurrentUser.loginId().orElse(null));
        }

        return postDetail;
    }

    /**
     * 게시물 상세 조회 + 조회수 1 증가
     * 조회수를 먼저 올린 뒤 조회하므로 응답에 증가된 조회수가 담김
     * @param condition
     * @return
     */
    @Transactional
    public PostDetailDto viewPostDetail(PostSearchDto condition){
        postRepository.increaseViewCnt(condition.getId());
        return searchPostDetail(condition);
    }

    /**
     * 게시물 등록
     * @param form
     * @return
     */
    @Transactional
    public Post savePost(PostFormDto form) {

        Post entity = form.toEntity();
        return postRepository.save(entity);
    }

    /**
     * 게시물 수정
     * @param form
     * @return
     */
    @Transactional
    public void updatePost(String postId, PostFormDto form) {

        Post entity = findActivePost(Long.valueOf(postId));
        CurrentUser.checkOwnerOrAdmin(entity.getRegId()); // 작성자 본인 또는 관리자만

        entity.updatePost(
                form.getTitle(),
                form.getContent(),
                form.getStatusCd() != null ? form.getStatusCd() : entity.getStatusCd() // 미전송 시 기존 상태 유지
        );
    }

    /**
     * 게시물 삭제 (소프트 삭제: delYn = Y)
     * 작성자 본인 또는 관리자만 가능
     * @param postId
     */
    @Transactional
    public void deletePost(Long postId) {
        Post entity = findActivePost(postId);
        CurrentUser.checkOwnerOrAdmin(entity.getRegId());
        entity.markDeleted();
    }

    /** 삭제되지 않은 글 조회 (없으면 404) */
    private Post findActivePost(Long postId) {
        return postRepository.findById(postId)
                .filter(p -> p.getDelYn() != YNCode.Y)
                .orElseThrow(() -> new NotFoundException("게시글이 존재하지 않습니다."));
    }

    /** 작성자 이메일은 가려서 내려주고, 본인 글 여부는 서버에서 판단 */
    private void applyWriterInfo(PostDetailDto post, String me) {
        post.setWriterEmail(EmailMasker.mask(post.getRegId()));
        post.setMine(me != null && me.equals(post.getRegId()));
    }
}
