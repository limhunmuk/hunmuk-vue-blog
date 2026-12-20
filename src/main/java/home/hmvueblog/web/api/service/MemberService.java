package home.hmvueblog.web.api.service;

import home.hmvueblog.domain.common.enums.StatusCode;
import home.hmvueblog.domain.member.MemberRepository;
import home.hmvueblog.domain.member.dto.MemberDetailDto;
import home.hmvueblog.domain.member.dto.MemberFormDto;
import home.hmvueblog.domain.member.dto.MemberSearchDto;
import home.hmvueblog.domain.member.entity.Member;
import home.hmvueblog.domain.notice.NoticeRepository;
import home.hmvueblog.domain.notice.dto.NoticeDetailDto;
import home.hmvueblog.domain.notice.dto.NoticeFormDto;
import home.hmvueblog.domain.notice.dto.NoticeSearchDto;
import home.hmvueblog.domain.notice.entity.Notice;
import home.hmvueblog.domain.member.dto.MyProfileDto;
import home.hmvueblog.domain.member.dto.MyProfileUpdateDto;
import home.hmvueblog.domain.member.dto.PasswordChangeDto;
import home.hmvueblog.domain.member.dto.WithdrawDto;
import home.hmvueblog.domain.post.PostRepository;
import home.hmvueblog.web.config.exception.UnauthorizedException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static home.hmvueblog.domain.member.entity.QMember.member;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final PostRepository postRepository;


    /**
     * 회원 목록 조회
     * @param condition
     * @return
     */
    public Page<?> searchMemberList(MemberSearchDto condition){
        return memberRepository.searchMemberList(condition);
    }

    /**
     * 회원 상세 조회
     * @param condition
     * @return
     */
    public MemberDetailDto searchMemberDetail(MemberSearchDto condition){
        return memberRepository.searchMemberDetail(condition);
    }

    /**
     * 회원 등록
     * @param form
     * @retur
     */
    @Transactional
    public Member saveMember(MemberFormDto form) {

        Member member = form.toEntity(passwordEncoder);
        return memberRepository.save(member);
    }

    /**
     * 회원 수정
     * @param memberForm
     * @return
     */
    @Transactional
    public Member updateMember(String id, MemberFormDto memberForm) {

        Member member = memberRepository.findById(Long.valueOf(id))
                .orElseThrow(() -> new IllegalArgumentException("회원이 존재하지 않습니다."));

        member.updateMember(
                memberForm.getNickName(),
                memberForm.getPhoneNumber(),
                memberForm.getAddress(),
                memberForm.getAddressDetail(),
                memberForm.getEmail(),
                memberForm.getIpAddress()
        );

        return member;
    }

    /**
     * 회원 삭제
     * @param id
     */
    public void deleteMember(Long id) {

        Member member = memberRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("공지사항이 존재하지 않습니다."));

        memberRepository.delete(member);
    }

    // ===================== 내 정보 (/api/me) =====================

    /** 로그인 ID 로 탈퇴하지 않은 회원 조회 (없으면 401: 탈퇴했거나 토큰이 잘못됨) */
    private Member findMe(String loginId) {
        return memberRepository.findByLoginId(loginId)
                .orElseThrow(() -> new UnauthorizedException("회원 정보를 찾을 수 없습니다. 다시 로그인해주세요."));
    }

    /** 내 정보 + 활동 통계 */
    public MyProfileDto getMyProfile(String loginId) {
        Member me = findMe(loginId);
        return new MyProfileDto(me,
                postRepository.countActiveByRegId(loginId),
                postRepository.sumViewCntByRegId(loginId));
    }

    /** 내 정보 수정 → 수정된 정보 반환 (프론트 로그인 정보 갱신용) */
    @Transactional
    public MemberDetailDto updateMyProfile(String loginId, MyProfileUpdateDto form) {
        Member me = findMe(loginId);
        me.updateProfile(
                form.getNickName().trim(),
                blankToNull(form.getPhoneNo()),
                blankToNull(form.getAddr()),
                blankToNull(form.getAddrDtl())
        );
        return MemberDetailDto.from(me);
    }

    /** 비밀번호 변경: 현재 비밀번호 확인 후 변경 */
    @Transactional
    public void changeMyPassword(String loginId, PasswordChangeDto form) {
        Member me = findMe(loginId);

        if (!passwordEncoder.matches(form.getCurrentPassword(), me.getPassword())) {
            throw new IllegalArgumentException("현재 비밀번호가 일치하지 않습니다.");
        }
        if (!form.getNewPassword().equals(form.getConfirmPassword())) {
            throw new IllegalArgumentException("새 비밀번호와 확인이 일치하지 않습니다.");
        }
        if (passwordEncoder.matches(form.getNewPassword(), me.getPassword())) {
            throw new IllegalArgumentException("현재 비밀번호와 다른 비밀번호를 입력해주세요.");
        }

        me.changePassword(passwordEncoder.encode(form.getNewPassword()));
    }

    /** 회원 탈퇴: 비밀번호 확인 후 소프트 삭제 (delYn = Y → 로그인/토큰 재발급 불가) */
    @Transactional
    public void withdraw(String loginId, WithdrawDto form) {
        Member me = findMe(loginId);

        if (!passwordEncoder.matches(form.getPassword(), me.getPassword())) {
            throw new IllegalArgumentException("비밀번호가 일치하지 않습니다.");
        }

        me.markDeleted();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
