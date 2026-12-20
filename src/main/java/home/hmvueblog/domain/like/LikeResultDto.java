package home.hmvueblog.domain.like;

/** 좋아요 토글 결과: 지금 내가 좋아요 상태인지 + 현재 좋아요 수 */
public record LikeResultDto(boolean liked, int likeCnt) {
}
