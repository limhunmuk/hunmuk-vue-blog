package home.hmvueblog.domain.like;

/**
 * 좋아요 대상 (테이블/컬럼 이름은 코드 안의 고정값만 사용 → SQL 에 사용자 입력이 섞이지 않음)
 * 테이블 생성: docs/sql/likes.sql
 */
public enum LikeTarget {

    POST("post_like", "article_id", "post", "article_id", "게시글"),
    NOTICE("notice_like", "notice_id", "notice", "notice_id", "공지사항");

    final String likeTable;     // 좋아요 기록 테이블
    final String likeFk;        // 좋아요 테이블의 대상 글 ID 컬럼
    final String targetTable;   // 대상 글 테이블 (like_cnt 보유)
    final String targetPk;      // 대상 글 PK 컬럼
    final String label;         // 메시지용 이름

    LikeTarget(String likeTable, String likeFk, String targetTable, String targetPk, String label) {
        this.likeTable = likeTable;
        this.likeFk = likeFk;
        this.targetTable = targetTable;
        this.targetPk = targetPk;
        this.label = label;
    }
}
