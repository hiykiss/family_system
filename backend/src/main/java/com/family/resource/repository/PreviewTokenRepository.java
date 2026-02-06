package com.family.resource.repository;

import com.family.resource.entity.PreviewToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface PreviewTokenRepository extends JpaRepository<PreviewToken, Long> {

    Optional<PreviewToken> findByToken(String token);

    @Modifying
    @Query("DELETE FROM PreviewToken p WHERE p.expiresAt < :currentTime")
    int deleteByExpiresAtBefore(@Param("currentTime") LocalDateTime currentTime);

    @Modifying
    @Query("DELETE FROM PreviewToken p WHERE p.resource.id = :resourceId")
    int deleteByResourceId(@Param("resourceId") Integer resourceId);
    
    void deleteByToken(String token);
}