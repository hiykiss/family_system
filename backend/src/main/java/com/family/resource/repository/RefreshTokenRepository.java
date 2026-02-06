package com.family.resource.repository;

import com.family.resource.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Integer> {
    
    /**
     * 根据Token ID查找Refresh Token
     */
    Optional<RefreshToken> findByTokenId(String tokenId);
    
    /**
     * 查找用户所有未撤销的Refresh Token
     */
    List<RefreshToken> findByUserIdAndRevokedAtIsNull(Integer userId);
    
    /**
     * 查找过期的Refresh Token
     */
    List<RefreshToken> findByExpiresAtBeforeAndRevokedAtIsNull(LocalDateTime expiresAt);
    
    /**
     * 撤销指定用户的所有Refresh Token
     */
    @Modifying
    @Query("UPDATE RefreshToken rt SET rt.revokedAt = :revokedAt WHERE rt.user.id = :userId AND rt.revokedAt IS NULL")
    void revokeAllByUserId(@Param("userId") Integer userId, @Param("revokedAt") LocalDateTime revokedAt);
    
    /**
     * 统计用户活跃的Refresh Token数量
     */
    @Query("SELECT COUNT(rt) FROM RefreshToken rt WHERE rt.user.id = :userId AND rt.revokedAt IS NULL")
    long countActiveTokensByUserId(@Param("userId") Integer userId);
    
    /**
     * 查找指定设备的Refresh Token
     */
    Optional<RefreshToken> findByUserIdAndDeviceInfoAndIpAddressAndRevokedAtIsNull(
            Integer userId, String deviceInfo, String ipAddress);
}
