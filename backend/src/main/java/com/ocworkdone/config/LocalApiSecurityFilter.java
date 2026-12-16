package com.ocworkdone.config;

import java.io.IOException;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ocworkdone.shared.exceptions.ApiErrorResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Checks browser origin and Host before multipart parsing or controller dispatch. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public final class LocalApiSecurityFilter extends OncePerRequestFilter {
    private final ObjectMapper objectMapper;
    private final String allowedOrigin;

    public LocalApiSecurityFilter(ObjectMapper objectMapper,
                                  @Value("${oc-work-done.cors.allowed-origin}") String allowedOrigin) {
        this.objectMapper = objectMapper;
        this.allowedOrigin = allowedOrigin;
    }

    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!request.getRequestURI().startsWith("/api/")) { chain.doFilter(request,response); return; }
        String code = rejectionCode(request);
        if (code == null) { chain.doFilter(request,response); return; }
        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        String message = switch (code) {
            case "HOST_NOT_ALLOWED" -> "Requests must use a loopback host name.";
            case "CROSS_SITE_REQUEST" -> "Cross-site browser requests are not allowed.";
            default -> "The request origin is not allowed.";
        };
        objectMapper.writeValue(response.getOutputStream(), new ApiErrorResponse(Instant.now(),403,code,"Forbidden",message,
                request.getRequestURI(),List.of()));
    }

    private String rejectionCode(HttpServletRequest request) {
        String hostHeader = request.getHeader("Host");
        String host = hostHeader == null ? request.getServerName() : parseHost(hostHeader);
        if (host == null || !(host.equals("localhost") || host.equals("127.0.0.1") || host.equals("[::1]") || host.equals("::1")))
            return "HOST_NOT_ALLOWED";
        String fetchSite = request.getHeader("Sec-Fetch-Site");
        if ("cross-site".equalsIgnoreCase(fetchSite)) return "CROSS_SITE_REQUEST";
        String origin = request.getHeader("Origin");
        if (origin != null && !origin.equals(allowedOrigin)) return "ORIGIN_NOT_ALLOWED";
        return null;
    }

    private static String parseHost(String header) {
        try {
            URI uri = URI.create("http://" + header);
            if (uri.getRawUserInfo() != null || uri.getRawPath() != null && !uri.getRawPath().isEmpty()) return null;
            String host = uri.getHost();
            return host == null ? null : host.toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException exception) { return null; }
    }
}
