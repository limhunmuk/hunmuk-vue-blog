package home.hmvueblog.web.api.controller;

import home.hmvueblog.domain.notice.dto.NoticeDetailDto;
import home.hmvueblog.domain.notice.dto.NoticeSearchDto;
import home.hmvueblog.domain.post.PostRepository;
import home.hmvueblog.domain.post.dto.PostDetailDto;
import home.hmvueblog.domain.post.dto.PostFormDto;
import home.hmvueblog.domain.post.dto.PostSearchDto;
import home.hmvueblog.domain.post.entity.Post;
import home.hmvueblog.web.api.service.PostService;
import home.hmvueblog.domain.like.LikeResultDto;
import home.hmvueblog.domain.like.LikeService;
import home.hmvueblog.domain.like.LikeTarget;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * @author hunmuk
 */
@RestController
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;
    private final LikeService likeService;

    /**
     * 게시물 목록 조회
     *
     * @param condition
     * @return
     */
    @GetMapping("/api/post")
    @ResponseBody
    public ResponseEntity<?> getPost(PostSearchDto condition) {

        Page<?> postList = postService.searchPostList(condition);

        if(postList.isEmpty()) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.ok(postList);
    }

    /**
     * 게시물 상세 조회
     *
     * @param id
     * @param condition
     * @return
     */
    @GetMapping("/api/post/{id}")
    @ResponseBody
    public ResponseEntity<?> getPostDetail(@PathVariable("id") String id, PostSearchDto condition,
                                           @RequestParam(value = "countView", defaultValue = "true") boolean countView) {

        condition.setId(Long.valueOf(id));

        // 상세 화면 조회 시에만 조회수 증가. 수정 화면처럼 내용만 불러올 때는 ?countView=false 로 호출
        PostDetailDto postDetail = countView
                ? postService.viewPostDetail(condition)
                : postService.searchPostDetail(condition);

        if(postDetail == null) {
            return ResponseEntity.notFound().build();
        }
        postDetail.setLiked(likeService.isLiked(LikeTarget.POST, postDetail.getPostId()));

        return ResponseEntity.ok(postDetail);
    }

    /**
     * 게시물 좋아요 / 취소 (토글, 로그인 필요)
     * @return { liked, likeCnt }
     */
    @PostMapping("/api/post/{id}/like")
    public ResponseEntity<LikeResultDto> togglePostLike(@PathVariable("id") Long id) {
        return ResponseEntity.ok(likeService.toggle(LikeTarget.POST, id));
    }

    /**
     * 게시물 등록
     *
     * @param form
     * @return
     */
    @PostMapping("/api/post")
    @ResponseBody
    public ResponseEntity<?> createPost(@RequestBody @Validated PostFormDto form) {

        Post post = postService.savePost(form);

        if(post == null) {
            return ResponseEntity.badRequest().build();
        }

        return ResponseEntity.ok(post.getId());
    }

    /**
     * 게시물 수정
     *
     * @param id
     * @param form
     * @return
     */
    @PutMapping("/api/post/{id}")
    @ResponseBody
    public ResponseEntity<?> updatePost(@PathVariable("id") String id, @RequestBody @Validated PostFormDto form) {

        try {
            postService.updatePost(id, form);
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().build();
        }

        return ResponseEntity.ok(id);
    }

    /**
     * 게시물 삭제 (작성자 본인 또는 관리자)
     *
     * @param id
     * @return
     */
    @DeleteMapping("/api/post/{id}")
    public ResponseEntity<?> deletePost(@PathVariable("id") Long id) {
        postService.deletePost(id);
        return ResponseEntity.ok().build();
    }


}
