package com.selfproject.gateway.model;

import java.util.ArrayList;
import java.util.List;

/**
 * 搜索相关 DTO + 统一返回体 Result<T>
 */
public class SearchModel {

    /**
     * POST /api/search 请求体
     */
    public static class SearchRequest {
        private String query;
        private String sessionId;

        public String getQuery() { return query; }
        public void setQuery(String query) { this.query = query; }
        public String getSessionId() { return sessionId; }
        public void setSessionId(String sessionId) { this.sessionId = sessionId; }
    }

    /**
     * POST /api/search 响应体（对应 Python 后端返回的 JSON）
     */
    public static class SearchResponse {
        private String query;
        private String enrichedQuery;
        private String answer;
        private String sessionId;
        private List<SourceInfo> sources = new ArrayList<>();

        public String getQuery() { return query; }
        public void setQuery(String query) { this.query = query; }
        public String getEnrichedQuery() { return enrichedQuery; }
        public void setEnrichedQuery(String enrichedQuery) { this.enrichedQuery = enrichedQuery; }
        public String getAnswer() { return answer; }
        public void setAnswer(String answer) { this.answer = answer; }
        public String getSessionId() { return sessionId; }
        public void setSessionId(String sessionId) { this.sessionId = sessionId; }
        public List<SourceInfo> getSources() { return sources; }
        public void setSources(List<SourceInfo> sources) { this.sources = sources; }
    }

    /**
     * 评论来源信息
     */
    public static class SourceInfo {
        private String content;
        private String sentiment;
        private Integer rating;

        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public String getSentiment() { return sentiment; }
        public void setSentiment(String sentiment) { this.sentiment = sentiment; }
        public Integer getRating() { return rating; }
        public void setRating(Integer rating) { this.rating = rating; }
    }
}
