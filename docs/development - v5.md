# Development - v5 概览

## 概述

v5版本实现了**领域驱动设计(DDD)架构重构**，这是一次重要的架构升级：
1. **领域驱动架构**：按业务领域重新组织代码结构，提高可维护性和可扩展性
2. **完善的Repository层**：丰富的数据访问方法，支持复杂查询和统计分析
3. **增强的评分算法**：7维度加权评分，支持营业时间智能匹配和吃腻惩罚机制
4. **全面的技术文档**：完整的架构设计文档和开发指南

## 主要变更

### 1. 领域驱动设计(DDD)架构

**新的目录结构**：
```
src/main/java/com/example/teamdining/
├── controller/                    # 表现层 - REST API控制器
├── service/                       # 应用层 - 业务服务编排
├── domain/                        # 领域层 - 按业务领域组织
│   ├── team/                      # 团队领域
│   │   ├── entity/                # 团队实体
│   │   ├── model/                 # 团队模型
│   │   └── repository/            # 团队数据访问
│   ├── merchant/                  # 商户领域
│   ├── user/                      # 用户特征领域
│   ├── scoring/                   # 评分领域
│   ├── crawler/                   # 数据爬取领域
│   └── common/                    # 通用领域模型
├── config/                        # 基础设施层 - 配置
└── scheduler/                     # 基础设施层 - 定时任务
```

**架构分层**：
- **表现层(Presentation)**：处理HTTP请求响应，参数验证
- **应用层(Application)**：业务流程编排，跨领域协调
- **领域层(Domain)**：核心业务逻辑，按领域组织
- **基础设施层(Infrastructure)**：数据持久化，外部服务

### 2. 领域模型设计

#### 团队领域 (Team Domain)
- **核心实体**：`TeamEntity`、`TeamMemberEntity`
- **业务模型**：`Team`
- **业务能力**：团队创建管理、成员邀请管理、团队特征聚合

#### 商户领域 (Merchant Domain)
- **核心实体**：`MerchantEntity`
- **业务模型**：`Merchant`
- **业务能力**：商户信息管理、数据爬取、特征提取

#### 用户特征领域 (User Feature Domain)
- **核心实体**：`UserFeatureEntity`、`UserVisitRecordEntity`
- **业务模型**：`UserFeature`、`TasteVector`、`VisitRecord`
- **业务能力**：用户偏好分析、消费行为跟踪、口味建模

#### 评分领域 (Scoring Domain)
- **核心模型**：`ScoreRequest`、`ScoreResult`、`FilterRequest`、`ExternalScoreRequest`
- **业务能力**：多维度评分算法、个性化推荐、智能过滤

#### 数据爬取领域 (Crawler Domain)
- **核心服务**：`MerchantCrawlerService`、`UserFeatureCrawlerService`
- **业务能力**：外部数据源集成、数据清洗标准化、增量更新策略

### 3. 完善的Repository层

**Spring Data JPA自动实现**：
```java
// 方法名自动生成SQL
findByUserId(String userId)                    // SELECT * FROM table WHERE user_id = ?
existsByTeamIdAndUserId(String teamId, String userId)  // SELECT COUNT(*) > 0 FROM table WHERE...
countByTeamId(String teamId)                   // SELECT COUNT(*) FROM table WHERE team_id = ?
```

**自定义JPQL查询**：
```java
@Query("SELECT m FROM MerchantEntity m WHERE m.crawlStatus = 'PENDING' OR m.lastCrawledAt < :threshold")
List<MerchantEntity> findMerchantsNeedingUpdate(@Param("threshold") LocalDateTime threshold);
```

**新增Repository功能**：
- **商户Repository**：地理位置范围查询、菜系JSON字段查询、爬取状态统计
- **用户Repository**：地理位置分析、消费范围查询、数据完整性统计
- **访问记录Repository**：用户行为分析、商户热度统计、消费统计
- **团队Repository**：活跃团队查询、创建趋势统计、受欢迎度分析

### 4. 增强的评分算法

**7维度加权评分**：
```java
weights.put("taste", 0.28);        // 口味匹配度
weights.put("distance", 0.22);     // 距离便利性  
weights.put("spend", 0.18);        // 消费匹配度
weights.put("tasteRating", 0.12);  // 口碑评分
weights.put("serviceRating", 0.12); // 服务评分
weights.put("businessHours", 0.06); // 营业时间匹配
weights.put("boredom", -0.08);     // 吃腻惩罚
```

**核心算法改进**：
1. **口味匹配算法**：
   - 余弦相似度计算口味向量匹配度(70%)
   - 菜系偏好匹配度(30%)
   - 支持甜度、辣度、咸度多维度特征

2. **距离评分算法**：
   - 地理位置优先级：集合点坐标 > 当前位置 > 常驻地址
   - 距离衰减函数：≤1km(1.0) → ≤3km(0.85) → ≤5km(0.7) → ≤10km(0.4) → >10km(0.1)

3. **营业时间匹配**：
   - 支持ISO格式和简化格式时间段解析
   - 完全覆盖(1.0) / 部分重叠(0.6) / 无重叠(0.0)

4. **吃腻惩罚机制**：
   - 统计30天内访问频次
   - ≥2次(-0.5分) / 1次(-0.2分) / 0次(无惩罚)

## 数据模型变更

### 实体关系优化

**团队实体关系**：
```java
@OneToMany(mappedBy = "team", cascade = CascadeType.ALL, orphanRemoval = true)
private List<TeamMemberEntity> members = new ArrayList<>();
```

**用户访问记录关系**：
```java
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "user_id", insertable = false, updatable = false)
private UserFeatureEntity user;
```

### 索引优化

**复合索引**：
```java
@Table(indexes = {
    @Index(name = "idx_user_visit", columnList = "user_id,visit_time"),
    @Index(name = "idx_merchant_visit", columnList = "merchant_id,visit_time")
})
```

## 新增功能

### 1. 数据统计分析

**商户爬取状态统计**：
```java
@Query("SELECT m.crawlStatus, COUNT(m) FROM MerchantEntity m GROUP BY m.crawlStatus")
List<Object[]> countByCrawlStatus();
```

**用户数据完整性统计**：
```java
@Query("SELECT COUNT(u) as total, COUNT(u.tasteVectorJson) as hasTasteVector, COUNT(u.currentLat) as hasCurrentLocation FROM UserFeatureEntity u")
Object[] getDataCompletenessStats();
```

**商户访问热度统计**：
```java
@Query("SELECT v.merchantId, COUNT(v), AVG(v.spend) FROM UserVisitRecordEntity v WHERE v.visitTime >= :since GROUP BY v.merchantId ORDER BY COUNT(v) DESC")
List<Object[]> getMerchantVisitStats(@Param("since") LocalDateTime since);
```

### 2. 高级查询功能

**地理位置范围查询**：
```java
@Query("SELECT m FROM MerchantEntity m WHERE m.lat BETWEEN :minLat AND :maxLat AND m.lng BETWEEN :minLng AND :maxLng")
List<MerchantEntity> findByLocationBounds(@Param("minLat") Double minLat, @Param("maxLat") Double maxLat, @Param("minLng") Double minLng, @Param("maxLng") Double maxLng);
```

**JSON字段查询**：
```java
@Query("SELECT m FROM MerchantEntity m WHERE m.cuisineTagsJson LIKE CONCAT('%\"', :cuisine, '\"%')")
List<MerchantEntity> findByCuisineContaining(@Param("cuisine") String cuisine);
```

**活跃用户分析**：
```java
@Query("SELECT tm.userId, COUNT(tm) as teamCount FROM TeamMemberEntity tm GROUP BY tm.userId HAVING COUNT(tm) > :minTeams ORDER BY COUNT(tm) DESC")
List<Object[]> findActiveUsers(@Param("minTeams") int minTeams);
```

### 3. 数据清理功能

**历史数据清理**：
```java
@Query("DELETE FROM UserVisitRecordEntity v WHERE v.visitTime < :before")
int deleteVisitsBefore(@Param("before") LocalDateTime before);
```

## 技术文档完善

### 1. 架构设计文档

- **`docs/TECH_DESIGN.md`**：完整的技术设计文档
  - 系统架构概述
  - 代码架构分层
  - 领域模型设计
  - 评分算法设计
  - 数据模型设计
  - REST API接口设计
  - 缓存与性能优化
  - 扩展性设计

### 2. 领域结构文档

- **`docs/DOMAIN_STRUCTURE.md`**：领域驱动架构说明
  - 重构概述
  - 新的目录结构
  - 领域模型说明
  - 重构收益
  - 迁移指南

### 3. Repository使用指南

- **`docs/REPOSITORY_GUIDE.md`**：Repository层使用指南
  - Spring Data JPA工作原理
  - 方法命名规则
  - 自定义查询示例
  - 性能优化建议
  - 常见问题解决

## 配置说明

### JPA实体扫描配置

```java
@EntityScan("com.example.teamdining.domain.*.entity")
@EnableJpaRepositories("com.example.teamdining.domain.*.repository")
```

### 应用配置保持不变

```properties
# 数据库配置（MySQL）
spring.datasource.url=jdbc:mysql://localhost:3306/teamdining
spring.datasource.username=root
spring.datasource.password=root

# Redis配置
spring.data.redis.host=localhost
spring.data.redis.port=6379

# JPA配置
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false
```

## 使用示例

### 1. 统计商户爬取状态

```java
List<Object[]> stats = merchantRepository.countByCrawlStatus();
for (Object[] stat : stats) {
    MerchantEntity.CrawlStatus status = (MerchantEntity.CrawlStatus) stat[0];
    Long count = (Long) stat[1];
    System.out.println(status + ": " + count);
}
```

### 2. 查询活跃用户

```java
List<Object[]> activeUsers = teamMemberRepository.findActiveUsers(2);
for (Object[] user : activeUsers) {
    String userId = (String) user[0];
    Long teamCount = (Long) user[1];
    System.out.println("用户 " + userId + " 参与了 " + teamCount + " 个团队");
}
```

### 3. 分析商户热度

```java
LocalDateTime since = LocalDateTime.now().minusDays(30);
List<Object[]> stats = userVisitRecordRepository.getMerchantVisitStats(since);
for (Object[] stat : stats) {
    String merchantId = (String) stat[0];
    Long visitCount = (Long) stat[1];
    Double avgSpend = (Double) stat[2];
    System.out.println("商户 " + merchantId + " 访问 " + visitCount + " 次，平均消费 " + avgSpend);
}
```

## 迁移指南

### 从v4迁移到v5

1. **导入路径更新**：
   ```java
   // 旧路径
   import com.example.teamdining.entity.TeamEntity;
   import com.example.teamdining.model.Team;
   
   // 新路径
   import com.example.teamdining.domain.team.entity.TeamEntity;
   import com.example.teamdining.domain.team.model.Team;
   ```

2. **Repository注入更新**：
   ```java
   @Autowired
   private com.example.teamdining.domain.team.repository.TeamRepository teamRepository;
   ```

3. **JPA配置更新**：
   ```java
   @EntityScan("com.example.teamdining.domain.*.entity")
   @EnableJpaRepositories("com.example.teamdining.domain.*.repository")
   ```

4. **功能保持兼容**：
   - 所有API接口保持不变
   - 数据库表结构保持不变
   - 业务逻辑保持不变

## 架构优势

### 1. 模块化设计
- **独立开发**：每个领域可以独立开发和测试
- **并行开发**：不同团队可以专注于不同领域
- **影响范围小**：新增功能时影响范围更小

### 2. 可维护性提升
- **职责清晰**：每个领域专注于特定业务能力
- **业务逻辑集中**：相关业务规则集中在对应领域内
- **代码组织优化**：按业务领域组织，便于理解和维护

### 3. 可扩展性增强
- **微服务准备**：清晰的领域边界便于未来微服务拆分
- **新功能扩展**：在领域边界内容易添加新功能
- **技术栈升级**：每个领域可以独立升级技术栈

### 4. 团队协作改善
- **知识边界**：开发人员可以专精特定业务领域
- **代码审查**：按领域进行代码审查更加高效
- **文档管理**：每个领域有独立的文档和规范

## 性能优化

### 1. Repository层优化
- **批量查询**：使用`findByIdIn`等批量查询方法
- **索引优化**：为常用查询字段添加复合索引
- **分页查询**：大数据量查询使用分页机制

### 2. 查询优化
- **懒加载**：合理使用`FetchType.LAZY`
- **JOIN优化**：使用`@EntityGraph`避免N+1查询
- **缓存策略**：继续使用Redis缓存热点数据

## 后续优化建议

1. **领域服务抽取**：将复杂业务逻辑从应用服务抽取到领域服务
2. **聚合根设计**：为每个领域定义聚合根，确保数据一致性
3. **领域事件**：引入领域事件机制，实现领域间松耦合通信
4. **值对象优化**：将基础类型封装为值对象，增强类型安全
5. **工厂模式**：为复杂对象创建引入工厂模式

## 注意事项

1. **向后兼容**：v5版本完全向后兼容，现有API和功能不受影响
2. **渐进式迁移**：可以逐步迁移到新的领域结构，不需要一次性完成
3. **文档同步**：代码结构变更后，相关文档已同步更新
4. **测试覆盖**：新的Repository方法需要添加相应的单元测试

v5版本通过领域驱动设计重构，为团餐推荐系统奠定了坚实的架构基础，提高了代码的可维护性、可扩展性和团队协作效率。