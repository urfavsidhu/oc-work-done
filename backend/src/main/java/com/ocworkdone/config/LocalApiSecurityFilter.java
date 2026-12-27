package com.ocworkdone.config;

import java.io.IOException;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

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
    private final Set<String> allowedOrigins;
    private final Set<String> allowedHosts;
    private final boolean cloudMode;

    public LocalApiSecurityFilter(ObjectMapper objectMapper,
                                  @Value("${oc-work-done.security.allowed-origins:http://localhost:5173}") String allowedOrigins,
                                  @Value("${oc-work-done.security.allowed-hosts:localhost,127.0.0.1,[::1]}") String allowedHosts,
                                  @Value("${oc-work-done.security.mode:local}") String mode) {
        this.objectMapper = objectMapper;
        this.allowedOrigins = split(allowedOrigins);
        this.allowedHosts = split(allowedHosts).stream().map(value -> value.toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
        this.cloudMode = "cloud".equalsIgnoreCase(mode);
        if (this.cloudMode && (this.allowedOrigins.isEmpty() || this.allowedHosts.isEmpty())) {
            throw new IllegalStateException("Cloud mode requires OC_WORK_DONE_ALLOWED_ORIGINS and OC_WORK_DONE_ALLOWED_HOSTS.");
        }
        if (this.cloudMode && (!this.allowedOrigins.stream().allMatch(LocalApiSecurityFilter::isHttpsOrigin)
                || !this.allowedHosts.stream().allMatch(LocalApiSecurityFilter::isExactHost))) {
            throw new IllegalStateException("Cloud origins must be exact HTTPS origins and cloud hosts must be exact host names without ports or paths.");
        }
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
            case "HOST_NOT_ALLOWED" -> cloudMode ? "The request host is not configured for this service." : "Requests must use a loopback host name.";
            case "CROSS_SITE_REQUEST" -> "Cross-site browser requests are not allowed.";
            default -> "The request origin is not allowed.";
        };
        objectMapper.writeValue(response.getOutputStream(), new ApiErrorResponse(Instant.now(),403,code,"Forbidden",message,
                request.getRequestURI(),List.of()));
    }

    private String rejectionCode(HttpServletRequest request) {
        String hostHeader = request.getHeader("Host");
        String host = hostHeader == null ? request.getServerName() : parseHost(hostHeader);
        if (host == null || !allowedHosts.contains(host)) return "HOST_NOT_ALLOWED";
        String fetchSite = request.getHeader("Sec-Fetch-Site");
        if (!cloudMode && "cross-site".equalsIgnoreCase(fetchSite)) return "CROSS_SITE_REQUEST";
        String origin = request.getHeader("Origin");
        if (origin != null && !allowedOrigins.contains(origin)) return "ORIGIN_NOT_ALLOWED";
        return null;
    }

    private static Set<String> split(String values) {
        if (values == null || values.isBlank()) return Set.of();
        return java.util.Arrays.stream(values.split(","))
                .map(String::trim).filter(value -> !value.isEmpty()).collect(Collectors.toUnmodifiableSet());
    }

    private static boolean isHttpsOrigin(String value) {
        if (value.contains("*") || value.contains(",")) return false;
        try {
            URI uri = URI.create(value);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null
                    && uri.getRawUserInfo() == null && (uri.getRawPath() == null || uri.getRawPath().isEmpty())
                    && uri.getRawQuery() == null && uri.getRawFragment() == null;
        } catch (IllegalArgumentException exception) { return false; }
    }

    private static boolean isExactHost(String value) {
        if (value.contains("*") || value.contains("://") || value.contains("/") || value.contains(",")) return false;
        String parsed = parseHost(value);
        return parsed != null && parsed.equalsIgnoreCase(value);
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
