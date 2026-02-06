package com.family.resource.service;

import com.family.resource.entity.LoginHistory;
import com.family.resource.entity.User;
import com.family.resource.repository.LoginHistoryRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class LoginHistoryService {

    @Autowired
    private LoginHistoryRepository loginHistoryRepository;

    /**
     * 记录登录
     */
    @Transactional
    public void recordLogin(User user, String deviceInfo, String ipAddress, String userAgent) {
        LoginHistory loginHistory = LoginHistory.builder()
                .user(user)
                .deviceInfo(deviceInfo)
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .loginAt(LocalDateTime.now())
                .build();

        loginHistoryRepository.save(loginHistory);
        log.debug("记录登录历史: userId={}, ip={}", user.getId(), ipAddress);
    }

    /**
     * 记录登出
     */
    @Transactional
    public void recordLogout(User user, String logoutReason) {
        Optional<LoginHistory> latestLogin = loginHistoryRepository
                .findFirstByUserIdAndLogoutAtIsNullOrderByLoginAtDesc(user.getId());

        if (latestLogin.isPresent()) {
            LoginHistory loginHistory = latestLogin.get();
            loginHistory.setLogoutAt(LocalDateTime.now());

            // 计算会话时长
            if (loginHistory.getLoginAt() != null) {
                Duration duration = Duration.between(loginHistory.getLoginAt(), loginHistory.getLogoutAt());
                loginHistory.setSessionDuration(duration.getSeconds());
            }

            loginHistory.setLogoutReason(logoutReason);
            loginHistoryRepository.save(loginHistory);

            log.debug("记录登出历史: userId={}, reason={}", user.getId(), logoutReason);
        }
    }

    /**
     * 获取用户的登录历史
     */
    public List<LoginHistory> getUserLoginHistory(Integer userId, int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        return loginHistoryRepository.findByUserIdOrderByLoginAtDesc(userId, pageable);
    }

    /**
     * 清理旧的登录历史
     */
    @Transactional
    public void cleanOldLoginHistory(int daysToKeep) {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(daysToKeep);
        int deletedCount = loginHistoryRepository.deleteOldLoginHistory(cutoff);
        log.info("清理旧登录历史: {}条", deletedCount);
    }
}