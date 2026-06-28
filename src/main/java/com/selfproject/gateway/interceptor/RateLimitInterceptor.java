package com.selfproject.gateway.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 限流拦截器 — Redis 固定窗口计数器
 * <p>
 * key: rate_limit:{username}:{minute-timestamp}
 * 超限返回 429
 */
@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(RateLimitInterceptor.class);

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Value("${rate-limit.max-requests-per-minute:30}")
    private int maxRequestsPerMinute;

    @Value("${rate-limit.enabled:true}")
    private boolean enabled;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws Exception {
        if (!enabled) {
            return true;
        }

        String username = (String) request.getAttribute("username");
        if (username == null) {
            return true; // JwtInterceptor 未执行或未设 username，放行让 JwtInterceptor 报错
        }

        // key: rate_limit:admin:1719500000（分钟级时间戳）
        long minute = System.currentTimeMillis() / 60000;
        String key = "rate_limit:" + username + ":" + minute;

        try {
            // 原子操作：SET NX EX（不存在才创建并设 TTL）+ INCR（存在则递增）
            Boolean isNew = redisTemplate.opsForValue()
                    .setIfAbsent(key, "1", 60, TimeUnit.SECONDS);
            Long count;
            if (Boolean.TRUE.equals(isNew)) {
                count = 1L;
            } else {
                count = redisTemplate.opsForValue().increment(key);
            }
            if (count != null && count > maxRequestsPerMinute) {
                sendError(response, 429, "请求过于频繁，每分钟最多 " + maxRequestsPerMinute + " 次");
                return false;
            }
        } catch (Exception e) {
            // Redis 不可用 → 降级放行（打日志）
            log.warn("Redis 限流失效，放行请求: {}", e.getMessage());
        }
        return true;
    }

    private void sendError(HttpServletResponse response, int code, String msg) throws IOException {
        response.setStatus(code);
        response.setContentType("application/json;charset=UTF-8");
        // 用 Jackson 序列化防 JSON 注入（msg 中的双引号/反斜杠会被正确转义）
        Map<String, Object> body = Map.of("code", code, "msg", msg, "data", null);
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
