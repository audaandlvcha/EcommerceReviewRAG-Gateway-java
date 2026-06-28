package com.selfproject.gateway.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.selfproject.gateway.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

/**
 * JWT 拦截器 — 校验 Authorization: Bearer <token>
 * <p>
 * 从 token 中提取 username 和 role，存入 request attribute，供后续使用
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

    @Autowired
    private JwtUtil jwtUtil;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws Exception {
        // 放行 OPTIONS（CORS 预检）
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            sendError(response, 401, "缺少 Authorization 头或格式错误");
            return false;
        }

        String token = authHeader.substring(7); // 去掉 "Bearer " 前缀
        try {
            String username = jwtUtil.getUsername(token);
            String role = jwtUtil.getRole(token);
            request.setAttribute("username", username);
            request.setAttribute("role", role);
            return true;
        } catch (Exception e) {
            sendError(response, 401, "token 无效或已过期: " + e.getMessage());
            return false;
        }
    }

    private void sendError(HttpServletResponse response, int code, String msg) throws IOException {
        response.setStatus(code);
        response.setContentType("application/json;charset=UTF-8");
        Map<String, Object> body = Map.of("code", code, "msg", msg, "data", null);
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
