package home.hmvueblog.domain.post.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.time.LocalDate;

@Data
public class PostSearchDto {

    private Long id;
    private String loginId;
    private Integer name;

    // ===== 목록 검색 조건 (값이 비어 있으면 조건에서 제외) =====
    /** 제목 검색어 (부분 일치, LIKE %검색어%) */
    private String title;
    /** 작성자 검색어 (닉네임 / 로그인ID / 등록자ID 부분 일치) */
    private String writer;
    /** 등록일 시작 (yyyy-MM-dd, 해당 일 00:00 부터) */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;
    /** 등록일 종료 (yyyy-MM-dd, 해당 일 23:59:59 까지 포함) */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;
    /** 작성자 로그인 ID 정확 일치 (내 게시물 조회용) */
    private String regId;

    private int page = 0;
    private int size = 10;
    private String sort = "id";

    /** 한 페이지 최대 건수 (size 를 너무 크게 요청해 전체를 가져가는 것을 방지) */
    private static final int MAX_SIZE = 50;

    /**
     * page 는 0부터 시작. 잘못된 값이 와도 안전한 범위로 보정
     * (정렬은 Repository 쿼리의 orderBy 를 사용)
     */
    public Pageable toPageable() {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_SIZE);
        return PageRequest.of(safePage, safeSize, Sort.by(sort));
    }
}
