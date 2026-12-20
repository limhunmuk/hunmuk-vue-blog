package home.hmvueblog.domain.common.entity;

import home.hmvueblog.domain.common.enums.YNCode;
import home.hmvueblog.web.config.IpHolder;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@MappedSuperclass
@SuperBuilder
@Getter
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SimpleBaseEntity {

    @CreatedBy
    @Column(nullable = false, updatable = false)
    protected String regId;

    @Column(updatable = false)
    protected String regIp;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    protected LocalDateTime regDt;

    @Convert(converter = YNCode.ConverterImpl.class)
    private YNCode delYn;

    /** 소프트 삭제: 실제로 지우지 않고 delYn = Y 로 표시 (목록/상세 조회에서 제외됨) */
    public void markDeleted() {
        this.delYn = YNCode.Y;
    }

    @PrePersist
    public void onCreate() {
        if (this.delYn == null) {
            this.delYn = YNCode.N; // 새로 저장하는 데이터는 기본적으로 '삭제 안 됨'
        }
        this.regIp = IpHolder.getIp();
    }
}
