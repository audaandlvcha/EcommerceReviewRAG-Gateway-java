package com.selfproject.gateway.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.selfproject.gateway.model.SearchModel.SearchRequest;
import com.selfproject.gateway.model.SearchModel.SearchResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import org.springframework.web.util.UriComponentsBuilder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;

/**
 * 搜索服务 — Redis 缓存 + RestTemplate 调用 Python RAG 后端
 */
@Service
public class SearchService {

    private static final Logger log = LoggerFactory.getLogger(SearchService.class);

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${python.rag.base-url}")
    private String pythonBaseUrl;

    // ==================== 普通搜索（含缓存） ====================

    /**
     * 搜索 + Redis 缓存
     * <p>
     * 缓存 key: search:MD5(query|sessionId)
     * TTL: 30 分钟
     */
    public SearchResponse search(String query, String sessionId) {
        String cacheKey = buildCacheKey(query, sessionId);

        // 1. 查 Redis 缓存
        try {
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                log.info("缓存命中: {}", cacheKey);
                return objectMapper.readValue(cached, SearchResponse.class);
            }
        } catch (Exception e) {
            log.warn("Redis 读取失败，跳过缓存: {}", e.getMessage());
        }

        // 2. 缓存未命中 → 调 Python 后端
        String url = pythonBaseUrl + "/api/search";
        SearchRequest request = new SearchRequest();
        request.setQuery(query);
        request.setSessionId(sessionId);

        SearchResponse response;
        try {
            response = restTemplate.postForObject(url, request, SearchResponse.class);
        } catch (ResourceAccessException e) {
            throw new RuntimeException("Python RAG 后端连接失败: " + e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("调用 Python 后端异常: " + e.getMessage());
        }

        if (response == null) {
            throw new RuntimeException("Python 后端返回空响应");
        }

        // 3. 写入 Redis 缓存（30 分钟）
        try {
            String json = objectMapper.writeValueAsString(response);
            redisTemplate.opsForValue().set(cacheKey, json, Duration.ofMinutes(30));
        } catch (Exception e) {
            log.warn("Redis 写入失败，跳过缓存: {}", e.getMessage());
        }

        return response;
    }

    // ==================== SSE 流式代理 ====================

    /**
     * SSE 流式搜索 — 直传 Python 后端的 text/event-stream
     * <p>
     * 不缓存。用 RestTemplate.execute() 做字节级代理，
     * Python 每发一个 chunk，网关立即 flush 给客户端。
     */
    public void streamSearch(String query, String sessionId, HttpServletResponse response) {
        try {
            // 用 UriComponentsBuilder 避免 URLEncoder 二次编码导致中文变成乱码
            String url = UriComponentsBuilder.fromHttpUrl(pythonBaseUrl + "/api/search/stream")
                    .queryParam("query", query)
                    .queryParam("session_id", sessionId != null ? sessionId : "")
                    .build()
                    .toUriString();

            // 设置 SSE 响应头
            response.setContentType("text/event-stream");
            response.setCharacterEncoding("UTF-8");
            response.setHeader("Cache-Control", "no-cache");
            response.setHeader("Connection", "keep-alive");
            response.setHeader("X-Accel-Buffering", "no");

            restTemplate.execute(url, HttpMethod.GET, null, clientHttpResponse -> {
                try (InputStream in = clientHttpResponse.getBody();
                     OutputStream out = response.getOutputStream()) {

                    byte[] buffer = new byte[4096];
                    int bytesRead;
                    while ((bytesRead = in.read(buffer)) != -1) {
                        out.write(buffer, 0, bytesRead);
                        out.flush();
                    }
                }
                return null;
            });

        } catch (ResourceAccessException e) {
            log.error("Python RAG 后端连接失败: {}", e.getMessage());
            try {
                String errorJson = "{\"code\":502,\"msg\":\"Python RAG 后端不可用\",\"data\":null}";
                response.getOutputStream().write(errorJson.getBytes(StandardCharsets.UTF_8));
            } catch (IOException ignored) {}
        } catch (Exception e) {
            // 客户端断开连接是 SSE 正常行为，不报错
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            if (!(cause instanceof IOException) || !isClientAbort((IOException) cause)) {
                log.error("SSE 代理异常: {}", e.getMessage());
            }
        }
    }

    // ==================== 私有方法 ====================

    /**
     * 构建缓存 key: search:MD5(query|sessionId)
     */
    private String buildCacheKey(String query, String sessionId) {
        String raw = query + "|" + (sessionId != null ? sessionId : "");
        return "search:" + md5(raw);
    }

    private String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5 算法不可用", e);
        }
    }

    private boolean isClientAbort(IOException e) {
        String msg = e.getMessage();
        if (msg == null) return false;
        String lower = msg.toLowerCase();
        return lower.contains("broken pipe")
                || lower.contains("connection reset")
                || lower.contains("abort");
    }
}
