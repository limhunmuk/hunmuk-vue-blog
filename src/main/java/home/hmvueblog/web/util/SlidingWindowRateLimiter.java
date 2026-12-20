package home.hmvueblog.web.util;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 키(IP 등)별 "최근 window 동안 max 번" 제한 (서버 메모리, 단일 서버용)
 */
public class SlidingWindowRateLimiter {

    private final int max;
    private final Duration window;
    private final Map<String, Deque<Instant>> hits = new ConcurrentHashMap<>();

    public SlidingWindowRateLimiter(int max, Duration window) {
        this.max = max;
        this.window = window;
    }

    /** 허용되면 기록하고 true, 초과면 false */
    public boolean tryAcquire(String key) {
        if (hits.size() > 10_000) {
            hits.clear(); // 메모리 보호 (드문 경우)
        }
        Instant now = Instant.now();
        Instant from = now.minus(window);
        Deque<Instant> q = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && q.peekFirst().isBefore(from)) {
                q.pollFirst();
            }
            if (q.size() >= max) {
                return false;
            }
            q.addLast(now);
            return true;
        }
    }
}
