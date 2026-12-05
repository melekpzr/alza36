package com.alza36.shared.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Security headers on every API response. The API only returns JSON, so its responses are never rendered, framed,
 * sniffed as another type or cached: a response may carry personal data and a session-bound result.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class SecurityHeadersFilter extends OncePerRequestFilter {

    private static final String CONTENT_SECURITY_POLICY = "Content-Security-Policy";
    private static final String API_POLICY = "default-src 'none'; frame-ancestors 'none'; base-uri 'none'";
    private static final String CONTENT_TYPE_OPTIONS = "X-Content-Type-Options";
    private static final String NO_SNIFF = "nosniff";
    private static final String FRAME_OPTIONS = "X-Frame-Options";
    private static final String DENY = "DENY";
    private static final String REFERRER_POLICY = "Referrer-Policy";
    private static final String NO_REFERRER = "no-referrer";
    private static final String CACHE_CONTROL = "Cache-Control";
    private static final String NO_STORE = "no-store";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        response.setHeader(CONTENT_SECURITY_POLICY, API_POLICY);
        response.setHeader(CONTENT_TYPE_OPTIONS, NO_SNIFF);
        response.setHeader(FRAME_OPTIONS, DENY);
        response.setHeader(REFERRER_POLICY, NO_REFERRER);
        response.setHeader(CACHE_CONTROL, NO_STORE);
        chain.doFilter(request, response);
    }
}
