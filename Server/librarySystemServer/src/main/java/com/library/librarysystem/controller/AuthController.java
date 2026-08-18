package com.library.librarysystem.controller;

import com.library.librarysystem.common.Result;
import com.library.librarysystem.common.annotation.OperationLog;
import com.library.librarysystem.dto.auth.*;
import com.library.librarysystem.security.JwtUtils;
import com.library.librarysystem.security.UserDetailsImpl;
import com.library.librarysystem.service.AuthService;
import com.library.librarysystem.service.CaptchaService;
import com.library.librarysystem.service.TokenBlacklistService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import java.util.HashMap;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final CaptchaService captchaService;
    private final JwtUtils jwtUtils;
    private final TokenBlacklistService tokenBlacklistService;

    /**
     * POST /api/auth/login
     */
    @OperationLog(module = "auth", operation = "用户登录")
    @PostMapping("/login")
    public Result<LoginResponse> login(@RequestBody LoginRequest req) {
        return Result.success(authService.login(req));
    }

    /**
     * POST /api/auth/register
     */
    @OperationLog(module = "auth", operation = "用户注册")
    @PostMapping("/register")
    public Result<LoginResponse> register(@Valid @RequestBody RegisterRequest req) {
        return Result.success(authService.register(req));
    }

    /**
     * POST /api/auth/logout
     *
     * Blacklists the current access token (from the Authorization header)
     * and the refresh token (from the request body) in Redis so that
     * neither can be used again until they naturally expire.
     */
    @OperationLog(module = "auth", operation = "退出登录")
    @PostMapping("/logout")
    public Result<Void> logout(@RequestBody(required = false) Map<String, String> body,
                               HttpServletRequest request) {
        // Blacklist access token
        String accessToken = extractBearerToken(request);
        if (accessToken != null && jwtUtils.validateToken(accessToken)) {
            Claims claims = jwtUtils.parseToken(accessToken);
            tokenBlacklistService.blacklist(claims.getId(), tokenBlacklistService.remainingTtlMs(claims));
        }

        // Blacklist refresh token so it can no longer be used to refresh
        String refreshToken = body != null ? body.get("refreshToken") : null;
        if (refreshToken != null && !refreshToken.isEmpty() && jwtUtils.validateToken(refreshToken)) {
            Claims claims = jwtUtils.parseToken(refreshToken);
            tokenBlacklistService.blacklist(claims.getId(), tokenBlacklistService.remainingTtlMs(claims));
        }

        return Result.success();
    }

    private String extractBearerToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }

    /**
     * POST /api/auth/refresh
     */
    @PostMapping("/refresh")
    public Result<LoginResponse> refresh(@RequestBody RefreshTokenRequest req) {
        return Result.success(authService.refreshToken(req.getRefreshToken()));
    }

    /**
     * GET /api/auth/captcha
     */
    @GetMapping("/captcha")
    public Result<CaptchaResponse> captcha() {
        return Result.success(captchaService.generateCaptcha());
    }

    /**
     * GET /api/auth/me — get current user info
     */
    @GetMapping("/me")
    public Result<LoginResponse> me(@AuthenticationPrincipal UserDetailsImpl userDetails) {
        return Result.success(authService.getCurrentUser(userDetails));
    }

    /**
     * POST /api/auth/forgot-password — reset password via email
     */
    @OperationLog(module = "auth", operation = "重置密码")
    @PostMapping("/forgot-password")
    public Result<Map<String, Object>> forgotPassword(@RequestBody Map<String, String> req) {
        String email = req.get("email");
        if (email == null || email.trim().isEmpty()) {
            return Result.badRequest("Email is required");
        }
        String newPassword = authService.resetPasswordByEmail(email.trim());
        Map<String, Object> result = new HashMap<>();
        result.put("message", "Password has been reset. Please check the new password below.");
        result.put("newPassword", newPassword);
        return Result.success(result);
    }

    /**
     * PUT /api/auth/password — change password
     */
    @OperationLog(module = "auth", operation = "修改密码")
    @PutMapping("/password")
    public Result<Void> changePassword(
            @AuthenticationPrincipal UserDetailsImpl userDetails,
            @Valid @RequestBody ChangePasswordRequest req) {
        authService.changePassword(userDetails.getId(), req);
        return Result.success();
    }
}
