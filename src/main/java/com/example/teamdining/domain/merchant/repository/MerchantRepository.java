package com.example.teamdining.domain.merchant.repository;

import com.example.teamdining.domain.merchant.entity.MerchantEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface MerchantRepository extends JpaRepository<MerchantEntity, String> {
    
    /**
     * 根据ID列表批量查询商户
     * Spring自动实现：SELECT * FROM merchant WHERE id IN (?, ?, ...)
     */
    List<MerchantEntity> findByIdIn(List<String> ids);
    
    /**
     * 查询需要更新的商户（待爬取、失败或超过指定时间未更新）
     * 自定义JPQL查询
     */
    @Query("SELECT m FROM MerchantEntity m WHERE m.crawlStatus = 'PENDING' OR m.crawlStatus = 'FAILED' OR m.lastCrawledAt IS NULL OR m.lastCrawledAt < :threshold")
    List<MerchantEntity> findMerchantsNeedingUpdate(@Param("threshold") LocalDateTime threshold);
    
    /**
     * 根据位置模糊查询
     * Spring自动实现：SELECT * FROM merchant WHERE location LIKE %?%
     */
    List<MerchantEntity> findByLocationContaining(String location);
    
    /**
     * 根据菜系标签模糊查询（JSON字段查询）
     * 自定义JPQL查询，因为需要在JSON字段中搜索
     */
    @Query("SELECT m FROM MerchantEntity m WHERE m.cuisineTagsJson LIKE CONCAT('%\"', :cuisine, '\"%')")
    List<MerchantEntity> findByCuisineContaining(@Param("cuisine") String cuisine);
    
    /**
     * 根据爬取状态查询
     * Spring自动实现：SELECT * FROM merchant WHERE crawl_status = ?
     */
    List<MerchantEntity> findByCrawlStatus(MerchantEntity.CrawlStatus status);
    
    /**
     * 分页查询所有商户
     * 继承自JpaRepository，无需重新声明
     */
    
    /**
     * 根据城市和菜系组合查询
     * 自定义JPQL查询，支持可选参数
     */
    @Query("SELECT m FROM MerchantEntity m WHERE " +
           "(:city IS NULL OR m.location LIKE CONCAT('%', :city, '%')) AND " +
           "(:cuisine IS NULL OR m.cuisineTagsJson LIKE CONCAT('%\"', :cuisine, '\"%'))")
    List<MerchantEntity> findByCityAndCuisine(@Param("city") String city, @Param("cuisine") String cuisine);
    
    /**
     * 根据地理位置范围查询商户
     * 自定义JPQL查询，用于距离过滤
     */
    @Query("SELECT m FROM MerchantEntity m WHERE " +
           "m.lat BETWEEN :minLat AND :maxLat AND " +
           "m.lng BETWEEN :minLng AND :maxLng")
    List<MerchantEntity> findByLocationBounds(@Param("minLat") Double minLat, 
                                              @Param("maxLat") Double maxLat,
                                              @Param("minLng") Double minLng, 
                                              @Param("maxLng") Double maxLng);
    
    /**
     * 统计各爬取状态的商户数量
     * 自定义JPQL查询，用于监控
     */
    @Query("SELECT m.crawlStatus, COUNT(m) FROM MerchantEntity m GROUP BY m.crawlStatus")
    List<Object[]> countByCrawlStatus();
}