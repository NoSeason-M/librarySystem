package com.library.librarysystem.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.library.librarysystem.common.annotation.OperationLog;
import com.library.librarysystem.entity.SysOperationLog;
import com.library.librarysystem.mapper.SysOperationLogMapper;
import com.library.librarysystem.security.UserDetailsImpl;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 操作日志切面：拦截标注了 {@link OperationLog} 的接口，自动写入 sys_operation_log。
 * - 敏感字段（密码/验证码/token 等）在入库前自动脱敏
 * - 日志写入失败绝不影响业务请求（捕获并忽略）
 */
@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {

    private final SysOperationLogMapper operationLogMapper;
    private final ObjectMapper objectMapper;

    /** 敏感字段：参数里出现这些 key 时值替换为 *** */
    private static final Pattern SENSITIVE_KEY = Pattern.compile(
            "(\"(?:password|oldPassword|newPassword|confirmPassword|captcha|captchaKey|captchaCode|accessToken|refreshToken|token)\"\\s*:\\s*\")[^\"]*(\")",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern USERNAME_KEY = Pattern.compile(
            "\"username\"\\s*:\\s*\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);

    private static final int MAX_PARAMS = 1000;
    private static final int MAX_ERROR = 500;

    @Around("@annotation(operationLog)")
    public Object record(ProceedingJoinPoint pjp, OperationLog operationLog) throws Throwable {
        long start = System.currentTimeMillis();
        boolean success = false;
        Throwable error = null;
        try {
            Object result = pjp.proceed();
            success = true;
            return result;
        } catch (Throwable t) {
            error = t;
            throw t;
        } finally {
            long duration = System.currentTimeMillis() - start;
            try {
                saveLog(pjp, operationLog, success, error, duration);
            } catch (Exception ignored) {
                // 日志写入失败不影响业务
            }
        }
    }

    private void saveLog(ProceedingJoinPoint pjp, OperationLog operationLog, boolean success,
                         Throwable error, long duration) {
        HttpServletRequest request = currentRequest();
        SysOperationLog log = new SysOperationLog();

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserDetailsImpl ud) {
            log.setUserId(ud.getId());
            log.setUsername(ud.getUsername());
        }

        String params = buildParams(pjp.getArgs());
        if (log.getUsername() == null) {
            // 未认证场景（如登录失败/注册），从请求体反查用户名便于审计
            String u = extractUsername(params);
            if (u != null) log.setUsername(u);
        }

        log.setModule(operationLog.module());
        log.setOperation(operationLog.operation());
        if (request != null) {
            log.setRequestIp(clientIp(request));
            log.setRequestMethod(request.getMethod());
            log.setRequestUrl(request.getRequestURI());
        }
        log.setRequestParams(params);
        log.setResult(success ? "success" : "error");
        log.setDuration(duration);
        if (error != null && error.getMessage() != null) {
            log.setErrorMsg(truncate(error.getMessage(), MAX_ERROR));
        }
        log.setCreateTime(LocalDateTime.now());
        operationLogMapper.insert(log);
    }

    /** 序列化请求参数并脱敏；只序列化可日志化的普通对象 */
    private String buildParams(Object[] args) {
        if (args == null || args.length == 0) return null;
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Object arg : args) {
            if (arg == null) continue;
            if (arg instanceof HttpServletRequest || arg instanceof HttpServletResponse
                    || arg instanceof MultipartFile) continue;
            String part;
            try {
                part = objectMapper.writeValueAsString(arg);
            } catch (Exception e) {
                part = String.valueOf(arg);
            }
            if (!first) sb.append(' ');
            sb.append(part);
            first = false;
        }
        if (sb.length() == 0) return null;
        String json = sb.toString();
        if (json.length() > MAX_PARAMS) json = json.substring(0, MAX_PARAMS);
        return SENSITIVE_KEY.matcher(json).replaceAll("$1***$2");
    }

    private String extractUsername(String params) {
        if (params == null) return null;
        Matcher m = USERNAME_KEY.matcher(params);
        return m.find() ? m.group(1) : null;
    }

    private HttpServletRequest currentRequest() {
        var attrs = RequestContextHolder.getRequestAttributes();
        return attrs instanceof ServletRequestAttributes sra ? sra.getRequest() : null;
    }

    private String clientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            int idx = xff.indexOf(',');
            return (idx > 0 ? xff.substring(0, idx) : xff).trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) return realIp.trim();
        return request.getRemoteAddr();
    }

    private String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() > max ? s.substring(0, max) : s;
    }
}
