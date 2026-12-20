package home.hmvueblog.web.config.exception;

/** 권한 없음 → 403 (GlobalExceptionHandler 에서 변환) */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
