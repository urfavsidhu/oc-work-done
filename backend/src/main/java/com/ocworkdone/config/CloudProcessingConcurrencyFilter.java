package com.ocworkdone.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ocworkdone.shared.exceptions.ApiErrorResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.Semaphore;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Keeps the single small cloud instance from running multiple image pipelines at once. */
@Component
@Profile("cloud")
@Order(Ordered.HIGHEST_PRECEDENCE + 30)
public final class CloudProcessingConcurrencyFilter extends OncePerRequestFilter {
    private static final Semaphore SLOT = new Semaphore(1);
    private final ObjectMapper objectMapper;
    private final Set<String> allowedOrigins;

    public CloudProcessingConcurrencyFilter(ObjectMapper objectMapper,
            @org.springframework.beans.factory.annotation.Value("${oc-work-done.cors.allowed-origins}") String origins) {
        this.objectMapper = objectMapper;
        this.allowedOrigins = Arrays.stream(origins.split(",")).map(String::trim)
                .filter(value -> !value.isEmpty()).collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        boolean processingRequest = "POST".equalsIgnoreCase(request.getMethod())
                && request.getRequestURI().startsWith("/api/v1/passport/");
        if (!processingRequest) { chain.doFilter(request, response); return; }
        if (!SLOT.tryAcquire()) {
            String origin = request.getHeader("Origin");
            if (origin != null && allowedOrigins.contains(origin)) {
                response.setHeader("Access-Control-Allow-Origin", origin);
                response.addHeader("Vary", "Origin");
            }
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            objectMapper.writeValue(response.getOutputStream(), new ApiErrorResponse(Instant.now(), 429,
                    "PROCESSING_CAPACITY_REACHED", "Processing capacity reached",
                    "The cloud service is processing another photo. Please retry shortly.", request.getRequestURI(), List.of()));
            return;
        }
        try { chain.doFilter(request, response); }
        finally { SLOT.release(); }
    }
}
