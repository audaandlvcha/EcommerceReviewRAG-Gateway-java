package com.selfproject.gateway.model;

/**
 * 登录相关 DTO
 */
public class AuthModel {

    /**
     * POST /api/auth/login 请求体
     */
    public static class LoginRequest {
        private String username;
        private String password;

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    /**
     * POST /api/auth/login 响应体
     */
    public static class LoginResponse {
        private String token;
        private String username;
        private String role;

        public LoginResponse() {}

        public LoginResponse(String token, String username, String role) {
            this.token = token;
            this.username = username;
            this.role = role;
        }

        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
    }
}
