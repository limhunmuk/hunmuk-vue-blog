package home.hmvueblog.domain.member.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import home.hmvueblog.domain.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Builder;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.Comment;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import static blog.hmbrunch.web.util.IPUtils.getClientIP;

@Entity
@Getter
@Setter
@Table(name = "member")
@NoArgsConstructor
@SuperBuilder
public class Member extends BaseEntity implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "member_id", nullable = false)
    private Long id;

    @Column(name = "login_id", length = 50)
    private String loginId;

    @Column(name = "password", length = 255)
    private String password;

    @Column(name = "mem_nm", length = 50)
    private String name;

    @Column(name = "nick_nm", length = 50)
    private String nickName;

    @Column(name = "mem_type", length = 5)
    @Comment("회원구분")
    private String memType;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", length = 20, nullable = false)
    @Comment("권한 (USER, ADMIN)")
    @Builder.Default
    private Role role = Role.USER;

    @Column(name = "join_dt")
    private LocalDate joinDt;

    @Column(name = "phone_no", length = 20)
    private String phoneNo;

    @Column(name = "addr", length = 50)
    private String addr;

    @Column(name = "addr_detail", length = 100)
    private String addrDtl;

    public Member(String loginId, String password, String name, String nickName, String memberType,
                  LocalDate joinDateTime, String phoneNumber, String address, String addressDetail, String regId, String regIp) {

        this.loginId = loginId;
        this.password = password;
        this.name = name;
        this.nickName = nickName;
        this.memType = memberType;
        this.role = Role.USER;
        this.joinDt = joinDateTime;
        this.phoneNo = phoneNumber;
        this.addr = address;
        this.addrDtl = addressDetail;
        this.regId = regId;
        this.regIp = regIp;
    }

    public void updateMember(String nickName,
                           String phoneNumber, String address, String addressDetail, String modId, String modIp) {

        this.nickName = nickName;
        this.phoneNo = phoneNumber;
        this.addr = address;
        this.addrDtl = addressDetail;
        this.modId = modId;
        this.modDt = LocalDateTime.now();
        this.modIp = modIp;
    }

    /** 내 정보 수정 (수정자/수정일시는 JPA Auditing, 수정 IP 는 @PreUpdate 가 채움) */
    public void updateProfile(String nickName, String phoneNo, String addr, String addrDtl) {
        this.nickName = nickName;
        this.phoneNo = phoneNo;
        this.addr = addr;
        this.addrDtl = addrDtl;
    }

    /** 비밀번호 변경 (암호화된 값을 받음) */
    public void changePassword(String encodedPassword) {
        this.password = encodedPassword;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        Role memberRole = this.role != null ? this.role : Role.USER;
        return AuthorityUtils.createAuthorityList(memberRole.getAuthority());
    }

    @Override
    public String getUsername() {
        return this.loginId;
    }

    @Override
    public boolean isAccountNonExpired() {
        return UserDetails.super.isAccountNonExpired();
    }

    @Override
    public boolean isAccountNonLocked() {
        return UserDetails.super.isAccountNonLocked();
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return UserDetails.super.isCredentialsNonExpired();
    }

    @Override
    public boolean isEnabled() {
        return UserDetails.super.isEnabled();
    }
}
