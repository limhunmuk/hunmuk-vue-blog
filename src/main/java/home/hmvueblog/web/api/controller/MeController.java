package home.hmvueblog.web.api.controller;

import home.hmvueblog.domain.member.dto.MemberDetailDto;
import home.hmvueblog.domain.member.dto.MyProfileDto;
import home.hmvueblog.domain.member.dto.MyProfileUpdateDto;
import home.hmvueblog.domain.member.dto.PasswordChangeDto;
import home.hmvueblog.domain.member.dto.WithdrawDto;
import home.hmvueblog.domain.post.dto.PostSearchDto;
import home.hmvueblog.web.api.service.MemberService;
import home.hmvueblog.web.api.service.PostService;
import home.hmvueblog.web.util.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 내 정보 API (프로필 / 설정 화면)
 *
 * 대상 회원을 URL 의 ID 가 아니라 "토큰의 로그인 사용자"로 정하므로
 * 다른 사람의 정보를 조회/수정할 수 없다. (SecurityConfig: 인증 필요)
 */
@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class MeController {

    private final MemberService memberService;
    private final PostService postService;

    /** 내 정보 + 활동 통계 */
    @GetMapping
    public ResponseEntity<MyProfileDto> me() {
        return ResponseEntity.ok(memberService.getMyProfile(CurrentUser.requireLoginId()));
    }

    /** 내 정보 수정 (닉네임, 연락처, 주소) → 수정된 회원 정보 반환 */
    @PutMapping
    public ResponseEntity<MemberDetailDto> updateMe(@RequestBody @Validated MyProfileUpdateDto form) {
        return ResponseEntity.ok(memberService.updateMyProfile(CurrentUser.requireLoginId(), form));
    }

    /** 비밀번호 변경 */
    @PutMapping("/password")
    public ResponseEntity<?> changePassword(@RequestBody @Validated PasswordChangeDto form) {
        memberService.changeMyPassword(CurrentUser.requireLoginId(), form);
        return ResponseEntity.ok(Map.of("message", "비밀번호가 변경되었습니다."));
    }

    /** 회원 탈퇴 (비밀번호 확인) */
    @DeleteMapping
    public ResponseEntity<?> withdraw(@RequestBody @Validated WithdrawDto form) {
        memberService.withdraw(CurrentUser.requireLoginId(), form);
        return ResponseEntity.ok(Map.of("message", "탈퇴가 완료되었습니다."));
    }

    /** 내가 쓴 게시물 목록 (페이지) */
    @GetMapping("/posts")
    public ResponseEntity<?> myPosts(PostSearchDto condition) {
        condition.setRegId(CurrentUser.requireLoginId()); // 클라이언트가 보낸 regId 는 무시하고 항상 본인
        return ResponseEntity.ok(postService.searchPostList(condition));
    }
}
