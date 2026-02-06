package com.family.resource.controller;

import com.family.resource.exception.TokenException;
import com.family.resource.entity.RefreshToken;
import com.family.resource.entity.User;
import com.family.resource.service.LoginHistoryService;
import com.family.resource.service.TokenService;
import com.family.resource.service.UserService;
import com.family.resource.util.DeviceInfoUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "${app.cors.allowed-origins:*}",
        allowCredentials = "true",
        exposedHeaders = "X-New-Access-Token")
public class AuthController {

    @Autowired
    private UserService userService;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private LoginHistoryService loginHistoryService;

    @Value("${app.security.refresh-token-cookie-name:refresh_token}")
    private String refreshTokenCookieName;

    @Value("${app.security.refresh-token-cookie-path:/api/auth/refresh}")
    private String refreshTokenCookiePath;

    @Value("${app.security.cookie-domain:localhost}")
    private String cookieDomain;

    @Value("${app.security.cookie-secure:false}")
    private boolean cookieSecure;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> request,
                                   HttpServletRequest httpRequest,
                                   HttpServletResponse httpResponse) {
        String username = request.get("username");
        String password = request.get("password");

        if (username == null || password == null || username.isEmpty() || password.isEmpty()) {
            return ResponseEntity.badRequest().body(createErrorResponse("用户名和密码不能为空"));
        }

        boolean isValid = userService.validateUser(username, password);

        if (isValid) {
            User user = userService.getUserByUsername(username);

            // 获取设备信息
            String deviceInfo = DeviceInfoUtil.getDeviceInfo(httpRequest);
            String ipAddress = DeviceInfoUtil.getClientIp(httpRequest);

            // 生成Token对
            String accessToken = tokenService.generateAccessToken(user);
            String refreshToken = tokenService.generateRefreshToken(user, deviceInfo, ipAddress);

            // 创建HttpOnly Cookie存储Refresh Token
            ResponseCookie refreshTokenCookie = createRefreshTokenCookie(refreshToken);

            // 记录登录历史
            loginHistoryService.recordLogin(user, deviceInfo, ipAddress,
                    httpRequest.getHeader("User-Agent"));

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "登录成功");
            response.put("user", Map.of(
                    "id", user.getId(),
                    "username", user.getUsername(),
                    "nickname", user.getNickname()
            ));
            response.put("accessToken", accessToken);
            response.put("accessTokenExpiry", System.currentTimeMillis() + 900000); // 15分钟

            log.info("用户登录成功: username={}, ip={}", username, ipAddress);

            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, refreshTokenCookie.toString())
                    .header("X-New-Access-Token", accessToken)
                    .body(response);
        } else {
            log.warn("登录失败: username={}, ip={}", username, DeviceInfoUtil.getClientIp(httpRequest));
            return ResponseEntity.badRequest().body(createErrorResponse("用户名或密码错误"));
        }
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refreshToken(@CookieValue(name = "refresh_token", required = false) String refreshTokenCookie,
                                         HttpServletRequest request,
                                         HttpServletResponse response) {
        try {
            if (refreshTokenCookie == null || refreshTokenCookie.isEmpty()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(createErrorResponse("缺少Refresh Token"));
            }

            // 获取设备信息
            String deviceInfo = DeviceInfoUtil.getDeviceInfo(request);
            String ipAddress = DeviceInfoUtil.getClientIp(request);

            // 刷新Token对
            Map<String, String> tokenPair = tokenService.refreshTokenPair(refreshTokenCookie, deviceInfo, ipAddress);

            // 创建新的Refresh Token Cookie
            ResponseCookie newRefreshTokenCookie = createRefreshTokenCookie(tokenPair.get("refreshToken"));

            Map<String, Object> responseBody = new HashMap<>();
            responseBody.put("success", true);
            responseBody.put("accessToken", tokenPair.get("accessToken"));
            responseBody.put("accessTokenExpiry", Long.parseLong(tokenPair.get("accessTokenExpiry")));
            responseBody.put("message", "Token刷新成功");

            log.info("Token刷新成功: ip={}", ipAddress);

            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, newRefreshTokenCookie.toString())
                    .header("X-New-Access-Token", tokenPair.get("accessToken"))
                    .body(responseBody);

        } catch (TokenException e) {
            log.warn("Token刷新失败: {}", e.getMessage());
            
            // Token无效时清理Cookie
            ResponseCookie clearCookie = createClearCookie();
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .header(HttpHeaders.SET_COOKIE, clearCookie.toString())
                    .body(createErrorResponse("Token刷新失败: " + e.getMessage()));
        } catch (Exception e) {
            log.error("Token刷新异常: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("服务器错误"));
        }
    }

    @GetMapping("/tokens")
    public ResponseEntity<?> getUserTokens(@RequestHeader("Authorization") String authHeader) {
        try {
            String token = authHeader.substring(7);
            String username = tokenService.getUsernameFromAccessToken(token);
            
            if (username == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(createErrorResponse("无效的Token"));
            }

            User user = userService.getUserByUsername(username);
            if (user == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(createErrorResponse("用户不存在"));
            }

            List<RefreshToken> activeTokens = tokenService.getUserActiveTokens(user.getId());
            
            List<Map<String, Object>> tokenInfoList = activeTokens.stream()
                    .map(tokenEntity -> {
                        Map<String, Object> info = new HashMap<>();
                        info.put("deviceInfo", tokenEntity.getDeviceInfo());
                        info.put("ipAddress", tokenEntity.getIpAddress());
                        info.put("lastUsedAt", tokenEntity.getLastUsedAt());
                        info.put("expiresAt", tokenEntity.getExpiresAt());
                        return info;
                    })
                    .collect(Collectors.toList());

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("tokens", tokenInfoList);
            response.put("total", tokenInfoList.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("获取用户Token列表失败: {}", e.getMessage());
            return ResponseEntity.badRequest().body(createErrorResponse("获取Token列表失败"));
        }
    }

    @PostMapping("/revoke-token")
    public ResponseEntity<?> revokeToken(@RequestHeader("Authorization") String authHeader,
                                        @RequestBody Map<String, String> request) {
        try {
            String token = authHeader.substring(7);
            String username = tokenService.getUsernameFromAccessToken(token);
            
            if (username == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(createErrorResponse("无效的Token"));
            }

            String deviceInfo = request.get("deviceInfo");
            String ipAddress = request.get("ipAddress");

            if (deviceInfo == null || ipAddress == null) {
                return ResponseEntity.badRequest().body(createErrorResponse("参数不完整"));
            }

            User user = userService.getUserByUsername(username);
            List<RefreshToken> tokens = tokenService.getUserActiveTokens(user.getId());
            
            // 撤销指定设备的Token
            tokens.stream()
                    .filter(t -> t.getDeviceInfo().equals(deviceInfo) && t.getIpAddress().equals(ipAddress))
                    .findFirst()
                    .ifPresent(t -> tokenService.revokeRefreshToken(t.getTokenId()));

            return ResponseEntity.ok(createSuccessResponse("Token已撤销"));

        } catch (Exception e) {
            log.error("撤销Token失败: {}", e.getMessage());
            return ResponseEntity.badRequest().body(createErrorResponse("撤销Token失败"));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(@CookieValue(name = "refresh_token", required = false) String refreshToken,
                                    @RequestHeader(value = "Authorization", required = false) String authHeader,
                                    HttpServletRequest request) {

        try {
            // 如果有Refresh Token，获取tokenId并撤销
            if (refreshToken != null) {
                var claims = tokenService.validateRefreshToken(refreshToken);
                String tokenId = claims.get("tokenId", String.class);
                tokenService.revokeRefreshToken(tokenId);

                // 记录登出历史
                String username = claims.getSubject();
                User user = userService.getUserByUsername(username);
                if (user != null) {
                    loginHistoryService.recordLogout(user, "USER_LOGOUT");
                }
            }
        } catch (Exception e) {
            // 忽略Token解析错误
            log.debug("登出时Token解析失败: {}", e.getMessage());
        }


        // 清理Cookie
        ResponseCookie clearCookie = createClearCookie();

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "注销成功");

        log.info("用户登出: ip={}", DeviceInfoUtil.getClientIp(request));

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, clearCookie.toString())
                .body(response);
    }

    @PostMapping("/logout-all")
    public ResponseEntity<?> logoutAll(@RequestHeader("Authorization") String authHeader,
                                       @RequestBody Map<String, String> request) {
        try {
            String token = authHeader.substring(7);
            String username = tokenService.getUsernameFromAccessToken(token);

            if (username != null) {
                User user = userService.getUserByUsername(username);
                if (user != null) {
                    tokenService.revokeAllUserTokens(user.getId());

                    // 记录登出历史
                    loginHistoryService.recordLogout(user, "LOGOUT_ALL");

                    log.info("用户在所有设备登出: username={}", username);
                }
            }

            return ResponseEntity.ok(createSuccessResponse("已在所有设备登出"));

        } catch (Exception e) {
            log.error("登出所有设备失败: {}", e.getMessage());
            return ResponseEntity.badRequest().body(createErrorResponse("登出失败"));
        }
    }

   @PostMapping("/validate")
public ResponseEntity<?> validateToken(@RequestHeader(value = "Authorization", required = false) String authHeader) {
    // ✅ 修复: 允许Authorization头为空的情况
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(createErrorResponse("缺少访问令牌"));
    }

    String token = authHeader.substring(7);
    
    try {
        var claims = tokenService.validateAccessToken(token);

        String username = claims.get("username", String.class);
        User user = userService.getUserByUsername(username);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(createErrorResponse("用户不存在"));
        }

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("authenticated", true);
        response.put("user", Map.of(
                "id", user.getId(),
                "username", user.getUsername(),
                "nickname", user.getNickname()
        ));

        return ResponseEntity.ok(response);

    } catch (TokenService.TokenException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(createErrorResponse("访问令牌无效"));
    }
}

     //测试
        @GetMapping("/test")
    public ResponseEntity<?> testConnection() {
        try {
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "后端服务正常运行");
            response.put("timestamp", System.currentTimeMillis());
            response.put("status", "OK");
            response.put("version", "1.0.0");
            
            log.info("后端连接测试成功");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("后端连接测试异常: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("后端服务异常: " + e.getMessage()));
        }
    }
    /**
     * 创建Refresh Token Cookie
     */
    private ResponseCookie createRefreshTokenCookie(String token) {
        return ResponseCookie.from(refreshTokenCookieName, token)
                .httpOnly(true)
                .secure(cookieSecure)
                .path(refreshTokenCookiePath)
                .maxAge(Duration.ofDays(7))  // 7天
                .sameSite("Strict")
                .domain(cookieDomain)
                .build();
    }

    /**
     * 创建清理Cookie
     */
    private ResponseCookie createClearCookie() {
        return ResponseCookie.from(refreshTokenCookieName, "")
                .httpOnly(true)
                .secure(cookieSecure)
                .path("/")
                .maxAge(0)
                .sameSite("Strict")
                .domain(cookieDomain)
                .build();
    }

    private Map<String, Object> createSuccessResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", message);
        return response;
    }

    private Map<String, Object> createErrorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return response;
    }
}