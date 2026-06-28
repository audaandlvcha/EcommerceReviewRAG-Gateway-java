package com.selfproject.gateway.service;

import com.selfproject.gateway.model.AuthModel.LoginResponse;
import com.selfproject.gateway.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户认证服务 — 无数据库，硬编码用户
 */
@Service
public class TokenService {

    /**
     * 内置用户：username → {password, role}
     */
    private static final Map<String, UserRecord> USERS = new HashMap<>();

    static {
        USERS.put("admin", new UserRecord("admin123", "ADMIN"));
        USERS.put("user", new UserRecord("user123", "USER"));
    }

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * 登录：校验用户密码 → 生成 JWT
     *
     * @return LoginResponse（包含 token）
     * @throws RuntimeException 用户名或密码错误
     */
    public LoginResponse login(String username, String password) {
        UserRecord record = USERS.get(username);
        if (record == null || !record.password.equals(password)) {
            throw new RuntimeException("用户名或密码错误");
        }

        String token = jwtUtil.createToken(username, record.role);
        return new LoginResponse(token, username, record.role);
    }

    // ---- inner class ----

    private static class UserRecord {
        final String password;
        final String role;

        UserRecord(String password, String role) {
            this.password = password;
            this.role = role;
        }
    }
}
