package com.learning.employeemanagement.security.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Never trusts a client-supplied X-Request-Id as the log correlation key
 * (an attacker could otherwise forge or collide another request's trace id).
 * A server-generated UUID is always the real trace id; a client-supplied
 * value, if present, is preserved separately as X-Client-Request-Id.
 */
@Component
@Order(10)
public class CorrelationIdFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Request-Id";
    public static final String CLIENT_HEADER = "X-Client-Request-Id";
    private static final String MDC_KEY = "requestId";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                     FilterChain filterChain) throws ServletException, IOException {
        String requestId = UUID.randomUUID().toString();
        String clientSuppliedId = request.getHeader(HEADER);

        MDC.put(MDC_KEY, requestId);
        response.setHeader(HEADER, requestId);
        if (clientSuppliedId != null && !clientSuppliedId.isBlank()) {
            response.setHeader(CLIENT_HEADER, clientSuppliedId);
        }

        long start = System.currentTimeMillis();
        try {
            filterChain.doFilter(request, response);
        } finally {
            logger.info(request.getMethod() + " " + request.getRequestURI()
                    + " -> " + response.getStatus()
                    + " (" + (System.currentTimeMillis() - start) + " ms)");
            MDC.remove(MDC_KEY);
        }
    }
}
