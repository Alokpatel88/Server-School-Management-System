package com.sms.shared.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sms.shared.response.ApiResponse;
import com.sms.shared.tenant.TenantContext;
import com.sms.shared.tenant.TenantSchemaManager;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final TenantSchemaManager tenantSchemaManager;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);
        try {
            Claims claims = jwtUtil.parseAndValidate(token);
            String email = claims.getSubject();
            String role = claims.get("role", String.class);
            String schoolCode = claims.get("schoolCode", String.class);

            if (schoolCode != null && !TenantContext.PUBLIC_SCHEMA.equalsIgnoreCase(schoolCode)) {
                if (!"SUPER_ADMIN".equalsIgnoreCase(role) && !tenantSchemaManager.isTenantHealthy(schoolCode)) {
                    writeError(response, HttpStatus.SERVICE_UNAVAILABLE, "TENANT_UNAVAILABLE",
                            "School service is temporarily unavailable: " + schoolCode);
                    return;
                }
                TenantContext.setTenant(schoolCode);
                MDC.put("tenantId", schoolCode);
            } else {
                TenantContext.setTenant(TenantContext.PUBLIC_SCHEMA);
                MDC.put("tenantId", TenantContext.PUBLIC_SCHEMA);
            }

            String authority = role.startsWith("ROLE_") ? role : "ROLE_" + role;
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(email, null, List.of(new SimpleGrantedAuthority(authority)));
            authentication.setDetails(claims);
            SecurityContextHolder.getContext().setAuthentication(authentication);

            filterChain.doFilter(request, response);
        } catch (ExpiredJwtException ex) {
            writeError(response, HttpStatus.UNAUTHORIZED, "TOKEN_EXPIRED", "Access token has expired.");
        } catch (JwtException | IllegalArgumentException ex) {
            writeError(response, HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Invalid authentication token.");
        } finally {
            SecurityContextHolder.clearContext();
            TenantContext.clear();
            MDC.remove("tenantId");
        }
    }

    private void writeError(HttpServletResponse response, HttpStatus status, String code, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), ApiResponse.error(code, message));
    }
}
