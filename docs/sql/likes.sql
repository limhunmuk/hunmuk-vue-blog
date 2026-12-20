-- =====================================================================
-- 게시글 / 공지 좋아요 (한 사람이 한 글에 한 번만)
--   - (글 ID, 회원 ID) 유니크 → 같은 사람이 두 번 눌러도 한 줄만 들어감
--   - 개수는 기존 post.like_cnt / notice.like_cnt 에 +1/-1 로 반영
-- =====================================================================

CREATE TABLE IF NOT EXISTS `hm-branch`.post_like (
    post_like_id BIGINT     NOT NULL AUTO_INCREMENT,
    article_id   BIGINT     NOT NULL COMMENT 'post.article_id',
    member_id    BIGINT     NOT NULL COMMENT 'member.member_id',
    reg_dt       DATETIME   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (post_like_id),
    UNIQUE KEY uk_post_like (article_id, member_id),
    KEY idx_post_like_member (member_id)
) COMMENT '게시글 좋아요';

CREATE TABLE IF NOT EXISTS `hm-branch`.notice_like (
    notice_like_id BIGINT   NOT NULL AUTO_INCREMENT,
    notice_id      BIGINT   NOT NULL COMMENT 'notice.notice_id',
    member_id      BIGINT   NOT NULL COMMENT 'member.member_id',
    reg_dt         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (notice_like_id),
    UNIQUE KEY uk_notice_like (notice_id, member_id),
    KEY idx_notice_like_member (member_id)
) COMMENT '공지사항 좋아요';

-- (선택) 기존 like_cnt 에 테스트용 숫자가 들어 있다면 0 으로 초기화
--   좋아요 기록 없이 숫자만 있으면, 취소할 수 없는 좋아요 수가 남게 됨
-- UPDATE `hm-branch`.post   SET like_cnt = 0;
-- UPDATE `hm-branch`.notice SET like_cnt = 0;

-- 롤백
-- DROP TABLE `hm-branch`.post_like;
-- DROP TABLE `hm-branch`.notice_like;
