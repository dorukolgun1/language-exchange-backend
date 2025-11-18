package app.languageexchange.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;


@Component
public class SecurityHeadersFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, 
                                   FilterChain filterChain) throws ServletException, IOException {
        

        response.setHeader("X-Frame-Options", "DENY");

        response.setHeader("X-Content-Type-Options", "nosniff");

        response.setHeader("X-XSS-Protection", "1; mode=block");

        response.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");

        response.setHeader("Content-Security-Policy", 
            "default-src 'self'; " +
            "script-src 'self' 'unsafe-inline'; " +
            "style-src 'self' 'unsafe-inline'; " +
            "img-src 'self' data: https:;");

        response.setHeader("Permissions-Policy", 
            "geolocation=(), microphone=(), camera=()");
        

        filterChain.doFilter(request, response);
    }
}

