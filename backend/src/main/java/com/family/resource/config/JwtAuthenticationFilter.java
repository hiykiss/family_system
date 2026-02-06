package com.family.resource.config;

import com.family.resource.exception.TokenException;
import com.family.resource.service.TokenService;
import com.family.resource.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private TokenService tokenService;

    @Autowired
    private UserService userService;

    // 不需要认证的路径
    // 删除或修改EXCLUDED_PATHS，确保资源接口需要认证
    private static final List<String> EXCLUDED_PATHS = Arrays.asList(
            "/api/auth/login",
            "/api/auth/register",
            "/api/auth/refresh",
            "/swagger-ui",
            "/v3/api-docs",
            "/favicon.ico",
            "/static/",
            "/index.html"
    );

    @Override
    protected void doFilterInternal(HttpServletRequest request, 
                                  HttpServletResponse response, 
                                  FilterChain filterChain) 
            throws ServletException, IOException {
        
        String requestPath = request.getRequestURI();

         String method = request.getMethod();
    
    log.info("===== JWT过滤器开始 =====");
    log.info("请求: {} {}", method, requestPath);
    log.info("请求参数: {}", request.getQueryString());
    log.info("Authorization头: {}", request.getHeader("Authorization"));

        
        // 关键修复：简化认证逻辑，确保所有非公开接口都经过认证
        if (shouldNotFilter(request)) {
            filterChain.doFilter(request, response);
            return;
        }
    
        String authHeader = request.getHeader("Authorization");
        String accessToken = null;
    
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            accessToken = authHeader.substring(7);
        }
    
        try {
            if (accessToken != null) {
                // 验证Access Token
                Claims claims = tokenService.validateAccessToken(accessToken);
                String username = claims.get("username", String.class);
            
            // 检查Token是否即将过期
            if (tokenService.isAccessTokenAboutToExpire(accessToken)) {
                response.setHeader("X-Token-Expiring-Soon", "true");
            }
    
            // 关键修复：确保所有需要认证的接口都能获取到username
            request.setAttribute("username", username);
            request.setAttribute("userId", claims.get("userId", Integer.class));
            
            log.debug("JWT认证成功: username={}, path={}", username, requestPath);
            
        } else {
            // 关键修复：只有当不是公开接口时才抛出缺少令牌的错误
            if (!isPublicEndpoint(requestPath)) {
                throw new TokenException("缺少访问令牌");
            }
        }
          log.info("✅ JWT过滤器通过，继续执行过滤器链");
        filterChain.doFilter(request, response);

        } catch (TokenException e) {
            log.warn("JWT认证失败: {} - {}", requestPath, e.getMessage());
            
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", e.getMessage());
            errorResponse.put("code", "TOKEN_INVALID");
            
            if (e.getMessage().contains("过期")) {
                errorResponse.put("code", "TOKEN_EXPIRED");
            }
    
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(new ObjectMapper().writeValueAsString(errorResponse));
            log.error("❌ JWT过滤器异常: {}", e.getMessage(), e);
            return; // 关键修复：认证失败时直接返回，不继续执行过滤器
           
        }
    
        filterChain.doFilter(request, response);
           log.info("===== JWT过滤器结束 =====");

}
    
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        // 只跳过真正的公开接口
        return 
        uri.startsWith("/api/auth/login") ||
               uri.startsWith("/api/auth/register") ||
               uri.startsWith("/api/auth/test") ||  
               uri.startsWith("/swagger") ||
               uri.startsWith("/v3/api-docs") ||
               uri.equals("/api/resources/shared") ||  // 共享资源是公开的
               uri.equals("/api/resources/test");      // 测试接口是公开的
    }


     /**
     * 判断请求路径是否为公开接口
     * @param requestPath 请求路径
     * @return true表示是公开接口，false表示需要认证
     */
    private boolean isPublicEndpoint(String requestPath) {
        // 检查路径是否在排除列表中
        for (String excludedPath : EXCLUDED_PATHS) {
            if (requestPath.startsWith(excludedPath)) {
                return true;
            }
        }
        
        // 额外的公开路径检查（与shouldNotFilter保持一致）
        return requestPath.startsWith("/api/auth/login") ||
               requestPath.startsWith("/api/auth/register") ||
               requestPath.startsWith("/api/auth/test") ||  
               requestPath.startsWith("/swagger") ||
               requestPath.startsWith("/v3/api-docs") ||
               requestPath.equals("/api/resources/shared") ||  // 共享资源是公开的
               requestPath.equals("/api/resources/test");      // 测试接口是公开的
    }

}