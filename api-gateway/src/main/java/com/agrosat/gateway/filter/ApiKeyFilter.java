package com.agrosat.gateway.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

@Slf4j
@Component
@Order(1)
public class ApiKeyFilter implements Filter {

    @Value("#{'${agrosat.valid-api-keys}'.split(',')}")
    private List<String> validApiKeys;

    // Endpoints públicos (não precisam de API Key)
    private static final List<String> PUBLIC_PATHS = List.of(
            "/swagger-ui", "/api-docs", "/actuator", "/health"
    );

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest  req  = (HttpServletRequest)  request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String path = req.getRequestURI();

        // Libera endpoints públicos
        boolean isPublic = PUBLIC_PATHS.stream().anyMatch(path::startsWith);
        if (isPublic) {
            chain.doFilter(request, response);
            return;
        }

        String apiKey = req.getHeader("X-API-Key");

        if (apiKey == null || apiKey.isBlank()) {
            log.warn("[api-gateway] Request without API Key: {} {}", req.getMethod(), path);
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.setContentType("application/json");
            resp.getWriter().write("""
                    {"success":false,"message":"API Key ausente. Informe o header X-API-Key.","errorCode":"MISSING_API_KEY"}
                    """);
            return;
        }

        if (!validApiKeys.contains(apiKey)) {
            log.warn("[api-gateway] Invalid API Key attempt: key={} path={}", apiKey.substring(0, Math.min(8, apiKey.length())) + "...", path);
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            resp.setContentType("application/json");
            resp.getWriter().write("""
                    {"success":false,"message":"API Key inválida ou sem permissão.","errorCode":"INVALID_API_KEY"}
                    """);
            return;
        }

        log.debug("[api-gateway] Authorized: {} {}", req.getMethod(), path);
        chain.doFilter(request, response);
    }
}
