package com.realestate.gateway.security;

import io.jsonwebtoken.Claims;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/**
 * Global gateway security filter:
 * - Blocks /internal/** routes from external access
 * - Strips untrusted client identity/internal headers
 * - Allows public endpoints without a token
 * - Validates JWT signature and expiry for protected endpoints, returning JSON 401 on failure
 */
@Component
public class JwtAuthGatewayFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthGatewayFilter.class);
    private static final Pattern PUBLIC_PROPERTY_DETAIL = Pattern.compile("^/api/properties/\\d+$");
    private static final Pattern PUBLIC_PROPERTY_SIMILAR = Pattern.compile("^/api/properties/\\d+/similar$");

    private final JwtUtil jwtUtil;

    public JwtAuthGatewayFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        HttpMethod method = request.getMethod();
        String path = request.getURI().getPath();

        if (HttpMethod.OPTIONS.equals(method)) {
            return chain.filter(exchange);
        }

        // Never expose service-to-service /internal/** endpoints via gateway
        if (path.equals("/internal") || path.startsWith("/internal/")) {
            log.warn("Blocked direct access attempt to internal endpoint: method={}, path={}", method, path);
            return writeJsonError(exchange, HttpStatus.FORBIDDEN, "Internal endpoints are not accessible");
        }

        // Strip any client-supplied internal or role headers so downstream services never trust them
        ServerHttpRequest sanitizedRequest = request.mutate()
                .headers(headers -> {
                    headers.remove("X-Internal-Key");
                    headers.remove("X-User-Id");
                    headers.remove("X-User-Role");
                    headers.remove("X-User-Email");
                })
                .build();
        ServerWebExchange sanitizedExchange = exchange.mutate().request(sanitizedRequest).build();

        if (isPublicEndpoint(method, path)) {
            log.debug("Forwarding public request: method={}, path={}", method, path);
            return chain.filter(sanitizedExchange);
        }

        String authHeader = sanitizedRequest.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.warn("Missing or malformed Authorization header: method={}, path={}", method, path);
            return writeJsonError(sanitizedExchange, HttpStatus.UNAUTHORIZED,
                    "Authentication required or token is invalid");
        }

        String token = authHeader.substring(7);
        try {
            Claims claims = jwtUtil.parseToken(token);
            Long userId = jwtUtil.getUserId(claims);
            String role = jwtUtil.getRole(claims);

            if (userId == null || role == null || role.isBlank()) {
                log.warn("JWT missing required claims for method={}, path={}", method, path);
                return writeJsonError(sanitizedExchange, HttpStatus.UNAUTHORIZED, "Invalid token claims");
            }

            log.debug("Gateway JWT verified: userId={}, role={}, method={}, path={}", userId, role, method, path);
            return chain.filter(sanitizedExchange);
        } catch (Exception ex) {
            log.warn("Gateway rejected invalid or expired JWT: method={}, path={}, reason={}",
                    method, path, ex.getClass().getSimpleName());
            return writeJsonError(sanitizedExchange, HttpStatus.UNAUTHORIZED, "Invalid or expired token");
        }
    }

    private boolean isPublicEndpoint(HttpMethod method, String path) {
        if ("/api/auth/login".equals(path) || "/api/auth/register".equals(path)) {
            return true;
        }
        if ("/actuator/health".equals(path) || "/actuator/info".equals(path)) {
            return true;
        }
        if (!HttpMethod.GET.equals(method)) {
            return false;
        }
        if (path.equals("/api/search") || path.startsWith("/api/search/")) {
            return true;
        }
        if (path.startsWith("/uploads/")) {
            return true;
        }
        if ("/api/properties/featured".equals(path)) {
            return true;
        }
        return PUBLIC_PROPERTY_DETAIL.matcher(path).matches()
                || PUBLIC_PROPERTY_SIMILAR.matcher(path).matches();
    }

    private Mono<Void> writeJsonError(ServerWebExchange exchange, HttpStatus status, String message) {
        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"message\":\"" + escapeJson(message) + "\"}";
        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

    private String escapeJson(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
