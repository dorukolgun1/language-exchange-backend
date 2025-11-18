package app.languageexchange.config;

import app.languageexchange.metrics.DomainMetrics;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;


@Component
public class MetricsInterceptor implements HandlerInterceptor {

    @Autowired
    private DomainMetrics metrics;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        request.setAttribute("startTime", System.currentTimeMillis());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        long startTime = (long) request.getAttribute("startTime");
        long duration = System.currentTimeMillis() - startTime;

        String path = request.getRequestURI();
        int status = response.getStatus();

        metrics.recordApiLatency(path, duration);

        if (status >= 400 && status < 500) {
            metrics.recordClientError(path);
        } else if (status >= 500) {
            metrics.recordServerError(path);
        }

        if (path.startsWith("/api/v1/discovery")) {
            metrics.recordDiscoveryRequest();
        } else if (path.startsWith("/api/v1/matches")) {
            metrics.recordMatchRequest();
            if (path.equals("/api/v1/matches/like") && request.getMethod().equals("POST")) {
                metrics.incLikesProcessed();
            }
        } else if (path.startsWith("/api/v1/conversations") || path.startsWith("/api/v1/messages")) {
            metrics.recordChatRequest();
        }
    }
}
