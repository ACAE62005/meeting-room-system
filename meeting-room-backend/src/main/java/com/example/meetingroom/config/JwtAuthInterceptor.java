package com.example.meetingroom.config;

import com.example.meetingroom.common.AuthException;
import com.example.meetingroom.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class JwtAuthInterceptor implements HandlerInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            throw new AuthException(401, "missing or invalid authorization header");
        }

        String token = authHeader.substring(BEARER_PREFIX.length());
        if (!jwtUtil.validateToken(token)) {
            throw new AuthException(401, "invalid or expired token");
        }

        Claims claims = jwtUtil.parseClaims(token);
        request.setAttribute("currentUserId", claims.get("userId"));
        request.setAttribute("currentUsername", claims.get("username"));
        request.setAttribute("currentUserRole", claims.get("role"));
        return true;
    }
}
