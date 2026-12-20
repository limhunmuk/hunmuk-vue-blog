package home.hmvueblog.domain.like;

import home.hmvueblog.domain.member.MemberRepository;
import home.hmvueblog.domain.member.entity.Member;
import home.hmvueblog.web.config.exception.NotFoundException;
import home.hmvueblog.web.config.exception.UnauthorizedException;
import home.hmvueblog.web.util.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 게시글 / 공지 좋아요 (토글)
 *
 * - 좋아요 기록: post_like / notice_like  (글 ID + 회원 ID 유니크)
 * - 개수: post.like_cnt / notice.like_cnt 를 DB 에서 직접 +1/-1 (동시에 눌러도 누락 없음)
 * - INSERT IGNORE + 영향받은 행 수로 판단 → 같은 사람이 동시에 두 번 눌러도 개수가 두 번 오르지 않음
 */
@Service
@RequiredArgsConstructor
public class LikeService {

    private final JdbcTemplate jdbcTemplate;
    private final MemberRepository memberRepository;

    /** 좋아요 ↔ 취소 전환 (로그인 필요) */
    @Transactional
    public LikeResultDto toggle(LikeTarget target, Long targetId) {
        String loginId = CurrentUser.requireLoginId();
        Member member = memberRepository.findByLoginId(loginId)
                .orElseThrow(() -> new UnauthorizedException("로그인 정보가 올바르지 않습니다. 다시 로그인해주세요."));
        checkActive(target, targetId);

        boolean liked;
        int removed = jdbcTemplate.update(
                "DELETE FROM " + target.likeTable + " WHERE " + target.likeFk + " = ? AND member_id = ?",
                targetId, member.getId());

        if (removed > 0) {
            liked = false;
            jdbcTemplate.update("UPDATE " + target.targetTable
                    + " SET like_cnt = GREATEST(COALESCE(like_cnt, 0) - 1, 0) WHERE " + target.targetPk + " = ?", targetId);
        } else {
            int added = jdbcTemplate.update(
                    "INSERT IGNORE INTO " + target.likeTable + " (" + target.likeFk + ", member_id, reg_dt) VALUES (?, ?, NOW())",
                    targetId, member.getId());
            liked = true;
            if (added > 0) {
                jdbcTemplate.update("UPDATE " + target.targetTable
                        + " SET like_cnt = COALESCE(like_cnt, 0) + 1 WHERE " + target.targetPk + " = ?", targetId);
            }
        }

        Integer likeCnt = jdbcTemplate.queryForObject(
                "SELECT COALESCE(like_cnt, 0) FROM " + target.targetTable + " WHERE " + target.targetPk + " = ?",
                Integer.class, targetId);
        return new LikeResultDto(liked, likeCnt != null ? likeCnt : 0);
    }

    /** 로그인 사용자가 이 글에 좋아요를 눌렀는지 (비로그인 → false) */
    @Transactional(readOnly = true)
    public boolean isLiked(LikeTarget target, Long targetId) {
        String loginId = CurrentUser.loginId().orElse(null);
        if (loginId == null || targetId == null) {
            return false;
        }
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM " + target.likeTable + " l JOIN member m ON m.member_id = l.member_id"
                        + " WHERE l." + target.likeFk + " = ? AND m.login_id = ?",
                Integer.class, targetId, loginId);
        return count != null && count > 0;
    }

    /** 삭제되지 않은 글인지 (없거나 삭제됐으면 404) */
    private void checkActive(LikeTarget target, Long targetId) {
        List<String> delYn = jdbcTemplate.queryForList(
                "SELECT del_yn FROM " + target.targetTable + " WHERE " + target.targetPk + " = ?",
                String.class, targetId);
        if (delYn.isEmpty() || "Y".equals(delYn.get(0))) {
            throw new NotFoundException("존재하지 않는 " + target.label + "입니다.");
        }
    }
}
