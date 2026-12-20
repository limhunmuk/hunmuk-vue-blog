package home.hmvueblog.web.config.exception;

/** 대상 없음 → 404 (GlobalExceptionHandler 에서 변환) */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
