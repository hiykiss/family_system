package com.family.resource.repository;

import com.family.resource.entity.LoginHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface LoginHistoryRepository extends JpaRepository<LoginHistory, Integer> {
    
    /**
     * 根据用户ID查找未登出的最新登录记录
     */
    Optional<LoginHistory> findFirstByUserIdAndLogoutAtIsNullOrderByLoginAtDesc(Integer userId);
    
   
 
    /**
     * 分页获取用户登录历史
     */
    @Query("SELECT lh FROM LoginHistory lh WHERE lh.user.id = :userId ORDER BY lh.loginAt DESC")
    List<LoginHistory> findByUserIdOrderByLoginAtDesc(@Param("userId") Integer userId, 
                                                     org.springframework.data.domain.Pageable pageable);
    
    /**
     * 清理旧的登录历史记录
     */
    @Modifying
    @Query("DELETE FROM LoginHistory lh WHERE lh.loginAt < :cutoff")
    int deleteOldLoginHistory(@Param("cutoff") LocalDateTime cutoff);
    
    /**
     * 统计用户登录次数
     */
    @Query("SELECT COUNT(lh) FROM LoginHistory lh WHERE lh.user.id = :userId")
    long countByUserId(@Param("userId") Integer userId);
    
    /**
     * 获取用户最后登录时间
     */
    @Query("SELECT MAX(lh.loginAt) FROM LoginHistory lh WHERE lh.user.id = :userId")
    Optional<LocalDateTime> findLastLoginTimeByUserId(@Param("userId") Integer userId);
}
