package com.example.teamdining.domain.user.repository;

import com.example.teamdining.domain.user.entity.UserVisitRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface UserVisitRecordRepository extends JpaRepository<UserVisitRecordEntity, Long> {
    
    /**
     * 查询用户的访问记录，按时间倒序
     * Spring自动实现：SELECT * FROM user_visit_record WHERE user_id = ? ORDER BY visit_time DESC
     */
    List<UserVisitRecordEntity> findByUserIdOrderByVisitTimeDesc(String userId);
    
    /**
     * 查询用户指定时间后的访问记录
     * 自定义JPQL查询
     */
    @Query("SELECT v FROM UserVisitRecordEntity v WHERE v.userId = :userId AND v.visitTime >= :since ORDER BY v.visitTime DESC")
    List<UserVisitRecordEntity> findRecentVisitsByUser(@Param("userId") String userId, @Param("since") LocalDateTime since);
    
    /**
     * 查询用户对特定商户的访问记录
     * 自定义JPQL查询
     */
    @Query("SELECT v FROM UserVisitRecordEntity v WHERE v.userId = :userId AND v.merchantId = :merchantId AND v.visitTime >= :since ORDER BY v.visitTime DESC")
    List<UserVisitRecordEntity> findUserVisitsToMerchantSince(@Param("userId") String userId, 
                                                               @Param("merchantId") String merchantId, 
                                                               @Param("since") LocalDateTime since);
    
    /**
     * 统计用户对商户的访问次数
     * 自定义JPQL查询
     */
    @Query("SELECT COUNT(v) FROM UserVisitRecordEntity v WHERE v.userId = :userId AND v.merchantId = :merchantId AND v.visitTime >= :since")
    Long countUserVisitsToMerchantSince(@Param("userId") String userId, 
                                        @Param("merchantId") String merchantId, 
                                        @Param("since") LocalDateTime since);
    
    /**
     * 查询商户的访问记录统计
     * 自定义JPQL查询，用于商户热度分析
     */
    @Query("SELECT v.merchantId, COUNT(v), AVG(v.spend) FROM UserVisitRecordEntity v WHERE v.visitTime >= :since GROUP BY v.merchantId ORDER BY COUNT(v) DESC")
    List<Object[]> getMerchantVisitStats(@Param("since") LocalDateTime since);
    
    /**
     * 查询用户的消费统计
     * 自定义JPQL查询
     */
    @Query("SELECT COUNT(v), AVG(v.spend), SUM(v.spend) FROM UserVisitRecordEntity v WHERE v.userId = :userId AND v.visitTime >= :since")
    Object[] getUserSpendingStats(@Param("userId") String userId, @Param("since") LocalDateTime since);
    
    /**
     * 查询用户最近访问的商户ID列表（去重）
     * 自定义JPQL查询
     */
    @Query("SELECT DISTINCT v.merchantId FROM UserVisitRecordEntity v WHERE v.userId = :userId AND v.visitTime >= :since ORDER BY MAX(v.visitTime) DESC")
    List<String> findRecentMerchantsByUser(@Param("userId") String userId, @Param("since") LocalDateTime since);
    
    /**
     * 删除指定时间之前的访问记录（数据清理）
     * 自定义JPQL删除查询
     */
    @Query("DELETE FROM UserVisitRecordEntity v WHERE v.visitTime < :before")
    int deleteVisitsBefore(@Param("before") LocalDateTime before);
}