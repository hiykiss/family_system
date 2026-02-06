package com.family.resource.service;

import com.family.resource.entity.PreviewToken;
import com.family.resource.entity.Resource;
import com.family.resource.repository.PreviewTokenRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
public class PreviewTokenService {
    
    @Autowired
    private PreviewTokenRepository previewTokenRepository;
    
    @Value("${preview.token.expiration:1800}") // 30分钟，单位秒
    private long previewTokenExpiration;
    
    /**
     * 生成预览令牌
     */
    @Transactional
    public String generatePreviewToken(Integer resourceId, String username) {
        // 清理过期的预览令牌
        cleanupExpiredTokens();
        
        String token = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = now.plusSeconds(previewTokenExpiration);
        
        PreviewToken previewToken = PreviewToken.builder()
                .token(token)
                .username(username)
                .createdAt(now)
                .expiresAt(expiresAt)
                .build();
        
        // 设置资源（这里需要Resource实体，实际使用时需要注入ResourceService）
        Resource resource = new Resource();
        resource.setId(resourceId);
        previewToken.setResource(resource);
        
        previewTokenRepository.save(previewToken);
        log.debug("生成预览令牌: resourceId={}, username={}", resourceId, username);
        
        return token;
    }
    
    /**
     * 验证预览令牌
     */
    @Transactional
    public boolean validatePreviewToken(String token, Integer resourceId, String username) {
        Optional<PreviewToken> previewTokenOpt = previewTokenRepository.findByToken(token);
        
        if (previewTokenOpt.isEmpty()) {
            log.warn("预览令牌不存在: token={}", token);
            return false;
        }
        
        PreviewToken previewToken = previewTokenOpt.get();
        
        // 检查令牌是否过期
        if (previewToken.isExpired()) {
            log.warn("预览令牌已过期: token={}", token);
            previewTokenRepository.delete(previewToken);
            return false;
        }
        
        // 检查资源ID是否匹配
        if (!previewToken.getResource().getId().equals(resourceId)) {
            log.warn("预览令牌资源不匹配: token={}, expected={}, actual={}", 
                    token, resourceId, previewToken.getResource().getId());
            return false;
        }
        
        // 检查用户名是否匹配
        if (!previewToken.getUsername().equals(username)) {
            log.warn("预览令牌用户不匹配: token={}, expected={}, actual={}", 
                    token, username, previewToken.getUsername());
            return false;
        }
        
        log.debug("预览令牌验证成功: token={}, resourceId={}, username={}", token, resourceId, username);
        return true;
    }
    
    /**
     * 清理过期的预览令牌
     */
     @Transactional
    public void cleanupExpiredTokens() {
        LocalDateTime now = LocalDateTime.now();
        int deletedCount = previewTokenRepository.deleteByExpiresAtBefore(now);
        
        if (deletedCount > 0) {
            log.info("清理过期预览令牌: {}条", deletedCount);
        }
    }
    
    /**
     * 撤销指定资源的预览令牌
     */
    @Transactional
    public void revokePreviewTokens(Integer resourceId) {
        int deletedCount = previewTokenRepository.deleteByResourceId(resourceId);
        log.info("撤销资源预览令牌: resourceId={}, count={}", resourceId, deletedCount);
    }
}