package com.family.resource.service;

import com.family.resource.entity.RefreshToken;
import com.family.resource.entity.User;
import com.family.resource.exception.TokenException;
import com.family.resource.repository.RefreshTokenRepository;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class TokenService {

    @Value("${jwt.access.secret:family-resource-secret-key-2024}")
    private String accessSecret;

    @Value("${jwt.refresh.secret:family-resource-refresh-secret-key-2024}")
    private String refreshSecret;

    @Value("${jwt.access.expiration:900000}")
    private Long accessExpiration;

    @Value("${jwt.refresh.expiration:604800000}")
    private Long refreshExpiration;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @PostConstruct
    public void init() {
        log.info("🔐 TokenService初始化完成");
        log.info("🔐 Access Secret长度: {}", accessSecret.length());
        log.info("🔐 Refresh Secret长度: {}", refreshSecret.length());
        log.info("🔐 Access Token有效期: {}分钟", accessExpiration / 60000);
        log.info("🔐 Refresh Token有效期: {}天", refreshExpiration / 86400000);
    }

    private SecretKey getAccessSigningKey() {
        // 确保密钥长度符合要求
        byte[] keyBytes = accessSecret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            // 如果密钥长度不足，使用Base64编码扩展
            byte[] extendedKey = new byte[32];
            System.arraycopy(keyBytes, 0, extendedKey, 0, Math.min(keyBytes.length, 32));
            return Keys.hmacShaKeyFor(extendedKey);
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    private SecretKey getRefreshSigningKey() {
        // 确保密钥长度符合要求
        byte[] keyBytes = refreshSecret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            // 如果密钥长度不足，使用Base64编码扩展
            byte[] extendedKey = new byte[32];
            System.arraycopy(keyBytes, 0, extendedKey, 0, Math.min(keyBytes.length, 32));
            return Keys.hmacShaKeyFor(extendedKey);
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * 生成Access Token
     */
    public String generateAccessToken(User user) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getId());
        claims.put("username", user.getUsername());
        claims.put("nickname", user.getNickname());
        claims.put("type", "ACCESS");
        claims.put("iat", System.currentTimeMillis());

        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + accessExpiration);

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(user.getUsername())
                .setIssuedAt(now)
                .setExpiration(expiryDate)
                .signWith(getAccessSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * 生成Refresh Token
     */
    @Transactional
    public String generateRefreshToken(User user, String deviceInfo, String ipAddress) {
        String tokenId = UUID.randomUUID().toString();

        Map<String, Object> claims = new HashMap<>();
        claims.put("tokenId", tokenId);
        claims.put("userId", user.getId());
        claims.put("type", "REFRESH");
        claims.put("iat", System.currentTimeMillis());

        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + refreshExpiration);

        String token = Jwts.builder()
                .setClaims(claims)
                .setSubject(user.getUsername())
                .setIssuedAt(now)
                .setExpiration(expiryDate)
                .signWith(getRefreshSigningKey(), SignatureAlgorithm.HS256)
                .compact();

        // 存储Refresh Token到数据库
        RefreshToken refreshToken = RefreshToken.builder()
                .tokenId(tokenId)
                .user(user)
                .deviceInfo(deviceInfo)
                .ipAddress(ipAddress)
                .expiresAt(expiryDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime())
                .lastUsedAt(LocalDateTime.now())
                .build();

        refreshTokenRepository.save(refreshToken);
        log.info("生成Refresh Token: tokenId={}, userId={}", tokenId, user.getId());

        return token;
    }

    /**
     * 验证Access Token
     */
    public Claims validateAccessToken(String token) {
        try {
            return Jwts.parserBuilder()
                    .setSigningKey(getAccessSigningKey())
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
        } catch (ExpiredJwtException e) {
            log.warn("Access Token已过期: {}", e.getMessage());
            throw new TokenException("Access Token已过期", e);
        } catch (JwtException e) {
            log.warn("Access Token验证失败: {}", e.getMessage());
            throw new TokenException("Access Token无效", e);
        }
    }

    /**
     * 验证Refresh Token
     */
    @Transactional
    public Claims validateRefreshToken(String token) {
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(getRefreshSigningKey())
                    .build()
                    .parseClaimsJws(token)
                    .getBody();

            // 验证Token类型
            if (!"REFRESH".equals(claims.get("type"))) {
                throw new TokenException("令牌类型错误");
            }

            String tokenId = claims.get("tokenId", String.class);

            // 从数据库验证Refresh Token
            RefreshToken refreshToken = refreshTokenRepository.findByTokenId(tokenId)
                    .orElseThrow(() -> new TokenException("Refresh Token不存在"));

            // 检查是否已撤销
            if (refreshToken.isRevoked()) {
                throw new TokenException("Refresh Token已被撤销");
            }

            // 检查是否过期
            if (refreshToken.isExpired()) {
                // 标记为已过期
                refreshToken.setRevokedAt(LocalDateTime.now());
                refreshTokenRepository.save(refreshToken);
                throw new TokenException("Refresh Token已过期");
            }

            // 更新最后使用时间
            refreshToken.setLastUsedAt(LocalDateTime.now());
            refreshTokenRepository.save(refreshToken);

            return claims;

        } catch (ExpiredJwtException e) {
            log.warn("Refresh Token已过期: {}", e.getMessage());
            throw new TokenException("Refresh Token已过期", e);
        } catch (JwtException e) {
            log.warn("Refresh Token验证失败: {}", e.getMessage());
            throw new TokenException("Refresh Token无效", e);
        }
    }

    /**
     * 刷新Token对
     */
    @Transactional
    public Map<String, String> refreshTokenPair(String refreshToken, String deviceInfo, String ipAddress) {
        Claims claims = validateRefreshToken(refreshToken);

        String tokenId = claims.get("tokenId", String.class);
        String username = claims.getSubject();
        Integer userId = claims.get("userId", Integer.class);

        // 查找用户
        User user = new User();
        user.setId(userId);
        user.setUsername(username);

        // 生成新的Token对
        String newAccessToken = generateAccessToken(user);
        String newRefreshToken = generateRefreshToken(user, deviceInfo, ipAddress);

        // 撤销旧的Refresh Token
        revokeRefreshToken(tokenId);

        Map<String, String> tokenPair = new HashMap<>();
        tokenPair.put("accessToken", newAccessToken);
        tokenPair.put("refreshToken", newRefreshToken);
        tokenPair.put("accessTokenExpiry", String.valueOf(System.currentTimeMillis() + accessExpiration));
        tokenPair.put("refreshTokenExpiry", String.valueOf(System.currentTimeMillis() + refreshExpiration));

        log.info("Token对刷新成功: userId={}, username={}", userId, username);
        return tokenPair;
    }

    /**
     * 撤销单个Refresh Token
     */
    @Transactional
    public void revokeRefreshToken(String tokenId) {
        refreshTokenRepository.findByTokenId(tokenId).ifPresent(refreshToken -> {
            refreshToken.setRevokedAt(LocalDateTime.now());
            refreshTokenRepository.save(refreshToken);
            log.info("撤销Refresh Token: tokenId={}", tokenId);
        });
    }

    /**
     * 撤销用户的所有Refresh Token
     */
    @Transactional
    public void revokeAllUserTokens(Integer userId) {
        List<RefreshToken> tokens = refreshTokenRepository.findByUserIdAndRevokedAtIsNull(userId);
        tokens.forEach(token -> {
            token.setRevokedAt(LocalDateTime.now());
            refreshTokenRepository.save(token);
        });
        log.info("撤销用户所有Refresh Token: userId={}, count={}", userId, tokens.size());
    }

    /**
     * 获取用户的所有活跃Refresh Token
     */
    public List<RefreshToken> getUserActiveTokens(Integer userId) {
        return refreshTokenRepository.findByUserIdAndRevokedAtIsNull(userId);
    }

    /**
     * 清理过期的Refresh Token
     */
    @Transactional
    public void cleanupExpiredTokens() {
        LocalDateTime now = LocalDateTime.now();
        List<RefreshToken> expiredTokens = refreshTokenRepository.findByExpiresAtBeforeAndRevokedAtIsNull(now);
        
        expiredTokens.forEach(token -> {
            token.setRevokedAt(now);
            refreshTokenRepository.save(token);
        });
        
        log.info("清理过期Refresh Token: count={}", expiredTokens.size());
    }

    /**
     * 从Access Token获取用户名
     */
    public String getUsernameFromAccessToken(String token) {
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(getAccessSigningKey())
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
            return claims.get("username", String.class);
        } catch (JwtException e) {
            log.warn("解析Access Token失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 检查Access Token是否即将过期（5分钟内过期）
     */
    public boolean isAccessTokenAboutToExpire(String token) {
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(getAccessSigningKey())
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
            
            Date expiration = claims.getExpiration();
            long timeUntilExpiry = expiration.getTime() - System.currentTimeMillis();
            return timeUntilExpiry <= 5 * 60 * 1000; // 5分钟
        } catch (JwtException e) {
            return true; // 如果解析失败，视为需要刷新
        }
    }

    /**
     * 自定义Token异常
     */
    public static class TokenException extends RuntimeException {
        public TokenException(String message) {
            super(message);
        }

        public TokenException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}