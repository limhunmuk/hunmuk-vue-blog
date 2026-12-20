package home.hmvueblog.web.api.controller;

import home.hmvueblog.domain.postcomment.dto.PostCommentDetailDto;
import home.hmvueblog.domain.postcomment.dto.PostCommentFormDto;
import home.hmvueblog.web.api.service.PostCommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 게시물 댓글 / 대댓글 API
 *
 *  GET    /api/post/{postId}/comments   댓글 트리 조회 (로그인 불필요 - SecurityConfig GET /api/post/** 허용)
 *  POST   /api/post/{postId}/comments   댓글/대댓글 등록 (로그인 필요)
 *  PUT    /api/comments/{commentId}     수정 (작성자 본인 또는 관리자)
 *  DELETE /api/comments/{commentId}     삭제 (작성자 본인 또는 관리자)
 */
@RestController
@RequiredArgsConstructor
public class PostCommentController {

    private final PostCommentService commentService;

    @GetMapping("/api/post/{postId}/comments")
    public ResponseEntity<List<PostCommentDetailDto>> list(@PathVariable("postId") Long postId) {
        return ResponseEntity.ok(commentService.getComments(postId));
    }

    @PostMapping("/api/post/{postId}/comments")
    public ResponseEntity<Long> create(@PathVariable("postId") Long postId,
                                       @RequestBody @Validated PostCommentFormDto form) {
        return ResponseEntity.ok(commentService.create(postId, form));
    }

    @PutMapping("/api/comments/{commentId}")
    public ResponseEntity<?> update(@PathVariable("commentId") Long commentId,
                                    @RequestBody @Validated PostCommentFormDto form) {
        commentService.update(commentId, form);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/api/comments/{commentId}")
    public ResponseEntity<?> delete(@PathVariable("commentId") Long commentId) {
        commentService.delete(commentId);
        return ResponseEntity.ok().build();
    }
}
