package home.hmvueblog.domain.member.dto;

import home.hmvueblog.domain.member.entity.Member;
import home.hmvueblog.domain.member.entity.Role;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 내 정보 (프로필 / 설정 화면용) - GET /api/me
 */
@Getter
public class MyProfileDto {

    private final Long id;
    private final String loginId;
    private final String name;
    private final String nickName;
    private final Role role;
    private final LocalDate joinDt;
    private final LocalDateTime regDt;   // 가입 일시 (joinDt 가 비어 있을 때 대신 표시)
    private final String phoneNo;
    private final String addr;
    private final String addrDtl;

    // 활동 통계
    private final long postCount;        // 내가 쓴 게시물 수
    private final long totalViewCnt;     // 내 게시물이 받은 조회수 합계

    public MyProfileDto(Member member, long postCount, long totalViewCnt) {
        this.id = member.getId();
        this.loginId = member.getLoginId();
        this.name = member.getName();
        this.nickName = member.getNickName();
        this.role = member.getRole();
        this.joinDt = member.getJoinDt();
        this.regDt = member.getRegDt();
        this.phoneNo = member.getPhoneNo();
        this.addr = member.getAddr();
        this.addrDtl = member.getAddrDtl();
        this.postCount = postCount;
        this.totalViewCnt = totalViewCnt;
    }
}
