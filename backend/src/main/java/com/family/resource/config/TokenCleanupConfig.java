package com.family.resource.config;

import com.family.resource.service.TokenService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Slf4j
@Configuration
@EnableScheduling
public class TokenCleanupConfig {

    @Autowired
    private TokenService tokenService;

    @Value("${app.token.cleanup.enabled:true}")
    private boolean cleanupEnabled;

    /**
     * 每小时清理一次过期Token
     */
    @Scheduled(fixedRateString = "${app.token.cleanup.interval:3600000}")
    public void cleanupExpiredTokens() {
        if (!cleanupEnabled) {
            return;
        }
        
        try {
            tokenService.cleanupExpiredTokens();
            log.info("定时清理过期Token任务执行完成");
        } catch (Exception e) {
            log.error("清理过期Token失败: {}", e.getMessage());
        }
    }
}
