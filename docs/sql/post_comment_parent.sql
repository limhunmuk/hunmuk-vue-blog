-- =====================================================================
-- 대댓글 지원: post_comment 에 부모 댓글 컬럼 추가
--   parent_comment_id 가 NULL  → 댓글
--   parent_comment_id 에 값     → 해당 댓글의 대댓글 (1단계까지만)
-- 기존 댓글은 모두 NULL(일반 댓글)로 유지됩니다.
-- =====================================================================
ALTER TABLE `hm-branch`.`post_comment`
    ADD COLUMN `parent_comment_id` BIGINT NULL COMMENT '부모 댓글 ID (대댓글일 때)' AFTER `article_id`,
    ADD INDEX `idx_post_comment_parent` (`parent_comment_id`),
    ADD CONSTRAINT `fk_post_comment_parent`
        FOREIGN KEY (`parent_comment_id`) REFERENCES `hm-branch`.`post_comment` (`article_comment_id`);

-- 되돌리기
-- ALTER TABLE `hm-branch`.`post_comment` DROP FOREIGN KEY `fk_post_comment_parent`;
-- ALTER TABLE `hm-branch`.`post_comment` DROP INDEX `idx_post_comment_parent`, DROP COLUMN `parent_comment_id`;

-- =====================================================================
-- (권장) 작성자/수정자 컬럼 길이 확장
--   reg_id / mod_id 에는 로그인 ID(이메일)가 저장됩니다. (JPA Auditing)
--   현재 varchar(20) 이라 20자를 넘는 이메일이면 저장이 실패하므로 member.login_id 와 같은 50 으로 늘립니다.
--   post / notice 테이블의 reg_id, mod_id 도 20자라면 같은 방식으로 늘려주세요.
-- =====================================================================
ALTER TABLE `hm-branch`.`post_comment`
    MODIFY COLUMN `reg_id` VARCHAR(50) NOT NULL,
    MODIFY COLUMN `mod_id` VARCHAR(50) NULL;

-- =====================================================================
-- (권장) post.status_cd 값 정리
--   Post 엔티티에 상태 코드 변환기(@Convert)가 빠져 있던 동안 저장된 글은
--   'A'(정상) 대신 순번 '0' 으로 들어가 있을 수 있습니다. ('1' = D 삭제, '2' = H 숨김)
--   코드에서 순번도 읽을 수 있게 처리했지만, 값을 맞춰두는 것을 권장합니다.
-- =====================================================================
UPDATE `hm-branch`.`post` SET `status_cd` = 'A' WHERE `status_cd` = '0';
UPDATE `hm-branch`.`post` SET `status_cd` = 'D' WHERE `status_cd` = '1';
UPDATE `hm-branch`.`post` SET `status_cd` = 'H' WHERE `status_cd` = '2';
