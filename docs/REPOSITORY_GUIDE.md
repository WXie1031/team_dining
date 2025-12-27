# Spring Data JPA Repository 使用指南

## Repository工作原理

Spring Data JPA提供了强大的数据访问抽象，让我们无需编写大量的SQL代码。

### 1. 自动方法实现

Spring会根据方法名自动生成SQL查询：

```java
// 方法名 → 自动生成的SQL
findByUserId(String userId)
// → SELECT * FROM user_feature WHERE user_id = ?

findByTeamIdAndUserId(String teamId, String userId) 
// → SELECT * FROM team_member WHERE team_id = ? AND user_id = ?

existsByTeamIdAndUserId(String teamId, String userId)
// → SELECT COUNT(*) > 0 FROM team_member WHERE team_id = ? AND user_id = ?

countByTeamId(String teamId)
// → SELECT COUNT(*) FROM team_member WHERE team_id = ?

findByLocationContaining(String location)
// → SELECT * FROM merchant WHERE location LIKE %?%

deleteByTeamIdAndUserId(String teamId, String userId)
// → DELETE FROM team_member WHERE team_id = ? AND user_id = ?
```

### 2. 支持的关键字

Spring Data JPA支持丰富的方法名关键字：

| 关键字 | 示例 | 生成的SQL条件 |
|--------|------|---------------|
| `And` | `findByNameAndAge` | `WHERE name = ? AND age = ?` |
| `Or` | `findByNameOrAge` | `WHERE name = ? OR age = ?` |
| `Between` | `findByAgeBetween` | `WHERE age BETWEEN ? AND ?` |
| `LessThan` | `findByAgeLessThan` | `WHERE age < ?` |
| `GreaterThan` | `findByAgeGreaterThan` | `WHERE age > ?` |
| `Like` | `findByNameLike` | `WHERE name LIKE ?` |
| `Containing` | `findByNameContaining` | `WHERE name LIKE %?%` |
| `StartingWith` | `findByNameStartingWith` | `WHERE name LIKE ?%` |
| `EndingWith` | `findByNameEndingWith` | `WHERE name LIKE %?` |
| `IsNull` | `findByAgeIsNull` | `WHERE age IS NULL` |
| `IsNotNull` | `findByAgeIsNotNull` | `WHERE age IS NOT NULL` |
| `In` | `findByIdIn` | `WHERE id IN (?, ?, ...)` |
| `NotIn` | `findByIdNotIn` | `WHERE id NOT IN (?, ?, ...)` |
| `OrderBy` | `findByAgeOrderByNameDesc` | `ORDER BY name DESC` |

### 3. 自定义JPQL查询

对于复杂查询，使用`@Query`注解：

```java
@Query("SELECT m FROM MerchantEntity m WHERE m.crawlStatus = 'PENDING' OR m.lastCrawledAt < :threshold")
List<MerchantEntity> findMerchantsNeedingUpdate(@Param("threshold") LocalDateTime threshold);

@Query("SELECT u FROM UserFeatureEntity u WHERE u.cuisinePrefsJson LIKE CONCAT('%\"', :cuisine, '\"%')")
List<UserFeatureEntity> findByCuisinePreference(@Param("cuisine") String cuisine);
```

### 4. 原生SQL查询

如果需要使用原生SQL：

```java
@Query(value = "SELECT * FROM merchant WHERE ST_Distance_Sphere(POINT(lng, lat), POINT(?1, ?2)) <= ?3", nativeQuery = true)
List<MerchantEntity> findWithinDistance(Double lng, Double lat, Double radiusMeters);
```

## 实际应用示例

### 商户Repository示例

```java
@Repository
public interface MerchantRepository extends JpaRepository<MerchantEntity, String> {
    
    // 1. 简单查询 - Spring自动实现
    List<MerchantEntity> findByIdIn(List<String> ids);
    List<MerchantEntity> findByLocationContaining(String location);
    List<MerchantEntity> findByCrawlStatus(MerchantEntity.CrawlStatus status);
    
    // 2. 复杂查询 - 自定义JPQL
    @Query("SELECT m FROM MerchantEntity m WHERE " +
           "m.crawlStatus = 'PENDING' OR m.crawlStatus = 'FAILED' OR " +
           "m.lastCrawledAt IS NULL OR m.lastCrawledAt < :threshold")
    List<MerchantEntity> findMerchantsNeedingUpdate(@Param("threshold") LocalDateTime threshold);
    
    // 3. JSON字段查询
    @Query("SELECT m FROM MerchantEntity m WHERE m.cuisineTagsJson LIKE CONCAT('%\"', :cuisine, '\"%')")
    List<MerchantEntity> findByCuisineContaining(@Param("cuisine") String cuisine);
    
    // 4. 统计查询
    @Query("SELECT m.crawlStatus, COUNT(m) FROM MerchantEntity m GROUP BY m.crawlStatus")
    List<Object[]> countByCrawlStatus();
}
```

### 用户访问记录Repository示例

```java
@Repository
public interface UserVisitRecordRepository extends JpaRepository<UserVisitRecordEntity, Long> {
    
    // 1. 排序查询 - Spring自动实现
    List<UserVisitRecordEntity> findByUserIdOrderByVisitTimeDesc(String userId);
    
    // 2. 时间范围查询 - 自定义JPQL
    @Query("SELECT v FROM UserVisitRecordEntity v WHERE v.userId = :userId AND v.visitTime >= :since ORDER BY v.visitTime DESC")
    List<UserVisitRecordEntity> findRecentVisitsByUser(@Param("userId") String userId, @Param("since") LocalDateTime since);
    
    // 3. 统计查询
    @Query("SELECT COUNT(v) FROM UserVisitRecordEntity v WHERE v.userId = :userId AND v.merchantId = :merchantId AND v.visitTime >= :since")
    Long countUserVisitsToMerchantSince(@Param("userId") String userId, @Param("merchantId") String merchantId, @Param("since") LocalDateTime since);
    
    // 4. 聚合查询
    @Query("SELECT v.merchantId, COUNT(v), AVG(v.spend) FROM UserVisitRecordEntity v WHERE v.visitTime >= :since GROUP BY v.merchantId ORDER BY COUNT(v) DESC")
    List<Object[]> getMerchantVisitStats(@Param("since") LocalDateTime since);
}
```

## 性能优化建议

### 1. 索引优化
确保查询字段有合适的索引：

```java
@Entity
@Table(name = "user_visit_record", indexes = {
    @Index(name = "idx_user_visit", columnList = "user_id,visit_time"),
    @Index(name = "idx_merchant_visit", columnList = "merchant_id,visit_time")
})
public class UserVisitRecordEntity {
    // ...
}
```

### 2. 分页查询
对于大数据量查询，使用分页：

```java
// Repository中继承PagingAndSortingRepository
Page<MerchantEntity> findByLocationContaining(String location, Pageable pageable);

// 使用时
Pageable pageable = PageRequest.of(0, 20, Sort.by("createdAt").descending());
Page<MerchantEntity> merchants = merchantRepository.findByLocationContaining("北京", pageable);
```

### 3. 懒加载优化
合理使用`@OneToMany`的fetch策略：

```java
@OneToMany(mappedBy = "team", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
private List<TeamMemberEntity> members = new ArrayList<>();
```

### 4. 批量操作
使用批量操作提高性能：

```java
// 批量保存
List<MerchantEntity> merchants = // ...
merchantRepository.saveAll(merchants);

// 批量删除
merchantRepository.deleteAllInBatch(merchantsToDelete);
```

## 常见问题

### 1. N+1查询问题
使用`@EntityGraph`或JOIN FETCH解决：

```java
@Query("SELECT t FROM TeamEntity t LEFT JOIN FETCH t.members WHERE t.id = :teamId")
Optional<TeamEntity> findByIdWithMembers(@Param("teamId") String teamId);
```

### 2. JSON字段查询
MySQL 5.7+支持JSON函数：

```java
@Query(value = "SELECT * FROM merchant WHERE JSON_CONTAINS(cuisine_tags_json, JSON_QUOTE(?1))", nativeQuery = true)
List<MerchantEntity> findByCuisineNative(String cuisine);
```

### 3. 事务管理
在Service层使用`@Transactional`：

```java
@Service
@Transactional
public class TeamService {
    // 所有方法都在事务中执行
}
```

这样，Repository接口就不需要手动实现SQL，Spring会根据方法名和注解自动处理数据库操作！