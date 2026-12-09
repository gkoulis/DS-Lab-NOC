package gr.hua.dit.noc.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class DirectoryRateLimit implements HandlerInterceptor {

    private final Map<String, Window> clients = new HashMap<>();
    private final int maximumRequests;
    private final long windowNanos;

    public DirectoryRateLimit(
        @Value("${noc.directory.max-requests}") int maximumRequests,
        @Value("${noc.directory.window}") Duration window
    ) {
        if (maximumRequests < 1 || window.isNegative() || window.isZero()) {
            throw new IllegalArgumentException("The directory limit and window must be positive");
        }

        this.maximumRequests = maximumRequests;
        this.windowNanos = window.toNanos();
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        long waitSeconds = this.reserveLookup(request.getUserPrincipal().getName());
        if (waitSeconds == 0) {
            return true;
        }

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader(HttpHeaders.RETRY_AFTER, Long.toString(waitSeconds));
        return false;
    }

    private synchronized long reserveLookup(String clientId) {
        long now = System.nanoTime();
        Window window = this.clients.get(clientId);
        if (window == null || now - window.start() >= this.windowNanos) {
            this.clients.put(clientId, new Window(now, 1));
            return 0;
        }

        if (window.requests() >= this.maximumRequests) {
            long remainingNanos = this.windowNanos - (now - window.start());
            return Math.ceilDiv(remainingNanos, 1_000_000_000L);
        }

        this.clients.put(clientId, new Window(window.start(), window.requests() + 1));
        return 0;
    }

    private record Window(long start, int requests) {
    }
}
