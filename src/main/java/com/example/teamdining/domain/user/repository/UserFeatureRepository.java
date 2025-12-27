package com.example.teamdining.domain.user.repository;

import com.example.teamdining.domain.user.entity.UserFeatureEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface UserFeatureRepository extends JpaRepository<UserFeatureEntity, String> {
    
    /**
     * 根据用户ID列表批量查询用户特征
     * Spring自动实现：SELECT * FROM user_feature WHERE user_id IN (?, ?, ...)
     */
    List<UserFeatureEntity> findByUserIdIn(List<String> userIds);
    
    /**
     * 查询需要更新特征的用户（超过指定时间未爬取）
     * 自定义JPQL查询
     */
    @Query("SELECT u FROM UserFeatureEntity u WHERE u.lastCrawledAt IS NULL OR u.lastCrawledAt < :threshold")
    List<UserFeatureEntity> findUsersNeedingUpdate(@Param("threshold") LocalDateTime threshold);
    
    /**
     * 根据地理位置范围查询用户
     * 自定义JPQL查询，用于地理位置分析
     */
    @Query("SELECT u FROM UserFeatureEntity u WHERE " +
           "u.currentLat BETWEEN :minLat AND :maxLat AND " +
           "u.currentLng BETWEEN :minLng AND :maxLng")
    List<UserFeatureEntity> findByCurrentLocationBounds(@Param("minLat") Double minLat, 
                                                         @Param("maxLat") Double maxLat,
                                                         @Param("minLng") Double minLng, 
                                                         @Param("maxLng") Double maxLng);
    
    /**
     * 根据平均消费范围查询用户
     * 自定义JPQL查询，用于消费分析
     */
    @Query("SELECT u FROM UserFeatureEntity u WHERE u.avgSpend BETWEEN :minSpend AND :maxSpend")
    List<UserFeatureEntity> findByAvgSpendRange(@Param("minSpend") Double minSpend, @Param("maxSpend") Double maxSpend);
    
    /**
     * 根据菜系偏好查询用户（JSON字段查询）
     * 自定义JPQL查询
     */
    @Query("SELECT u FROM UserFeatureEntity u WHERE u.cuisinePrefsJson LIKE CONCAT('%\"', :cuisine, '\"%')")
    List<UserFeatureEntity> findByCuisinePreference(@Param("cuisine") String cuisine);
    
    /**
     * 统计用户特征数据完整性
     * 自定义JPQL查询，用于数据质量监控
     */
    @Query("SELECT " +
           "COUNT(u) as total, " +
           "COUNT(u.tasteVectorJson) as hasTasteVector, " +
           "COUNT(u.currentLat) as hasCurrentLocation, " +
           "COUNT(u.homeLat) as hasHomeLocation, " +
           "COUNT(u.avgSpend) as hasAvgSpend " +
           "FROM UserFeatureEntity u")
    Object[] getDataCompletenessStats();
}