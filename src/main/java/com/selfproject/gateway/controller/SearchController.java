package com.selfproject.gateway.controller;

import com.selfproject.gateway.model.Result;
import com.selfproject.gateway.model.SearchModel.SearchRequest;
import com.selfproject.gateway.model.SearchModel.SearchResponse;
import com.selfproject.gateway.service.SearchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 搜索接口 — 需要 token（由 JwtInterceptor 校验）
 */
@RestController
@RequestMapping("/api/search")
public class SearchController {

    private static final Logger log = LoggerFactory.getLogger(SearchController.class);

    @Autowired
    private SearchService searchService;

    /**
     * 普通搜索
     * POST /api/search
     * Body: {"query": "...", "sessionId": "..."}
     */
    @PostMapping
    public Result<SearchResponse> search(@RequestBody SearchRequest request) {
        if (request.getQuery() == null || request.getQuery().trim().isEmpty()) {
            return Result.error(400, "query 不能为空");
        }

        try {
            SearchResponse data = searchService.search(
                    request.getQuery().trim(),
                    request.getSessionId());
            return Result.success(data);
        } catch (RuntimeException e) {
            log.error("搜索异常: {}", e.getMessage());
            return Result.error(502, e.getMessage());
        }
    }

    /**
     * SSE 流式搜索
     * GET /api/search/stream?query=...&sessionId=...
     */
    @GetMapping("/stream")
    public void stream(@RequestParam("query") String query,
                       @RequestParam(value = "sessionId", required = false) String sessionId,
                       HttpServletResponse response) {
        if (query == null || query.trim().isEmpty()) {
            response.setContentType("application/json;charset=UTF-8");
            try {
                response.getWriter().write("{\"code\":400,\"msg\":\"query 不能为空\",\"data\":null}");
            } catch (IOException ignored) {}
            return;
        }

        searchService.streamSearch(query.trim(), sessionId, response);
    }
}
