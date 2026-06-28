package com.selfproject.gateway.controller;

import com.selfproject.gateway.model.AuthModel.LoginRequest;
import com.selfproject.gateway.model.AuthModel.LoginResponse;
import com.selfproject.gateway.model.Result;
import com.selfproject.gateway.service.TokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口 — 无需 token
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private TokenService tokenService;

    /**
     * 登录
     * POST /api/auth/login
     * Body: {"username": "admin", "password": "admin123"}
     */
    @PostMapping("/login")
    public Result<LoginResponse> login(@RequestBody LoginRequest request) {
        if (request.getUsername() == null || request.getUsername().trim().isEmpty()
                || request.getPassword() == null || request.getPassword().trim().isEmpty()) {
            return Result.error(400, "用户名和密码不能为空");
        }

        try {
            LoginResponse data = tokenService.login(
                    request.getUsername().trim(),
                    request.getPassword().trim());
            return Result.success(data);
        } catch (RuntimeException e) {
            return Result.error(401, e.getMessage());
        }
    }
}
