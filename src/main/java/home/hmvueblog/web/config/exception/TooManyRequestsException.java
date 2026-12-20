package home.hmvueblog.web.config.exception;

/** 요청 횟수 제한 초과 → 429 */
public class TooManyRequestsException extends RuntimeException {
    public TooManyRequestsException(String message) {
        super(message);
    }
}
