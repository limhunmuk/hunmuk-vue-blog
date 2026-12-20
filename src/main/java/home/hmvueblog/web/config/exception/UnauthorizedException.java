package home.hmvueblog.web.config.exception;

/** 로그인 필요 / 인증 실패 → 401 (GlobalExceptionHandler 에서 변환) */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
