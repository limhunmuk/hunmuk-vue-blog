package home.hmvueblog.web.config.exception;

/** 외부 서비스(날씨 API 등) 장애 → 503 (GlobalExceptionHandler 에서 변환) */
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
