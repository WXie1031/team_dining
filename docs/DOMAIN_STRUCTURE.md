# 团餐推荐系统 - 领域驱动架构重构

## 重构概述

本次重构将原有的传统分层架构改造为**领域驱动设计(DDD)**架构，按业务领域重新组织代码结构，提高代码的可维护性和可扩展性。

## 新的目录结构

```
src/main/java/com/example/teamdining/
├── controller/                    # 表现层 - REST API控制器
│   ├── TeamController.java
│   └── MerchantController.java
├── service/                       # 应用层 - 业务服务编排
│   ├── TeamService.java
│   ├── MerchantService.java
│   ├── UserFeatureService.java
│   ├── ScoringService.java
│   └── CacheService.java
├── domain/                        # 领域层 - 按业务领域组织
│   ├── team/                      # 团队领域
│   │   ├── entity/
│   │   │   ├── TeamEntity.java
│   │   │   └── TeamMemberEntity.java
│   │   ├── model/
│   │   │   └── Team.java
│   │   └── repository/
│   │       ├── TeamRepository.java
│   │       └── TeamMemberRepository.java
│   ├── merchant/                  # 商户领域
│   │   ├── entity/
│   │   │   └── MerchantEntity.java
│   │   ├── model/
│   │   │   └── Merchant.java
│   │   └── repository/
│   │       └── MerchantRepository.java
│   ├── user/                      # 用户特征领域
│   │   ├── entity/
│   │   │   ├── UserFeatureEntity.java
│   │   │   └── UserVisitRecordEntity.java
│   │   ├── model/
│   │   │   ├── UserFeature.java
│   │   │   ├── TasteVector.java
│   │   │   └── VisitRecord.java
│   │   └── repository/
│   │       ├── UserFeatureRepository.java
│   │       └── UserVisitRecordRepository.java
│   ├── scoring/                   # 评分领域
│   │   └── model/
│   │       ├── ScoreRequest.java
│   │       ├── ScoreResult.java
│   │       ├── FilterRequest.java
│   │       └── ExternalScoreRequest.java
│   ├── crawler/                   # 数据爬取领域
│   │   └── service/
│   │       ├── MerchantCrawlerService.java
│   │       └── UserFeatureCrawlerService.java
│   └── common/                    # 通用领域模型
│       └── model/
│           └── LocationPoint.java
├── config/                        # 基础设施层 - 配置
│   ├── AppConfig.java
│   ├── CorsConfig.java
│   └── RedisConfig.java
├── scheduler/                     # 基础设施层 - 定时任务
│   └── MerchantCrawlScheduler.java
└── Application.java               # 应用启动类
```

## 领域模型说明

### 1. 团队领域 (Team Domain)
**业务职责**: 团队管理、成员邀请、团队特征聚合

**核心实体**:
- `TeamEntity`: 团队数据实体
- `TeamMemberEntity`: 团队成员关系实体
- `Team`: 团队业务模型

**关键业务规则**:
- 团队创建者自动成为成员
- 成员邀请时触发用户特征更新
- 支持地理位置信息收集

### 2. 商户领域 (Merchant Domain)
**业务职责**: 商户信息管理、数据爬取、特征提取

**核心实体**:
- `MerchantEntity`: 商户数据实体
- `Merchant`: 商户业务模型

**关键业务规则**:
- 支持多维度口味向量
- 营业时间智能解析
- 爬取状态跟踪

### 3. 用户特征领域 (User Feature Domain)
**业务职责**: 用户偏好分析、消费行为跟踪、口味建模

**核心实体**:
- `UserFeatureEntity`: 用户特征实体
- `UserVisitRecordEntity`: 访问记录实体
- `UserFeature`: 用户特征模型
- `TasteVector`: 多维口味向量模型

**关键业务规则**:
- 多维口味向量计算(甜度、辣度、咸度)
- 地理位置分层管理(当前位置、常驻位置)
- 消费行为历史跟踪

### 4. 评分领域 (Scoring Domain)
**业务职责**: 多维度评分算法、个性化推荐、智能过滤

**核心模型**:
- `ScoreRequest`: 评分请求模型
- `ScoreResult`: 评分结果模型
- `FilterRequest`: 过滤请求模型
- `ExternalScoreRequest`: 外部数据评分请求

**关键业务规则**:
- 7维度加权评分算法
- 营业时间智能匹配
- 吃腻惩罚机制

### 5. 数据爬取领域 (Crawler Domain)
**业务职责**: 外部数据源集成、数据清洗、增量更新

**核心服务**:
- `MerchantCrawlerService`: 商户数据爬虫
- `UserFeatureCrawlerService`: 用户特征爬虫

**关键业务规则**:
- 多数据源适配
- 失败重试机制
- 增量更新策略

## 重构收益

### 1. 代码组织优化
- **按业务领域组织**: 相关的实体、模型、仓储放在同一领域下
- **职责清晰**: 每个领域专注于特定的业务能力
- **依赖关系明确**: 领域间依赖关系更加清晰

### 2. 可维护性提升
- **模块化设计**: 每个领域可以独立开发和测试
- **业务逻辑集中**: 相关业务规则集中在对应领域内
- **扩展性增强**: 新增业务功能时影响范围更小

### 3. 团队协作改善
- **并行开发**: 不同团队可以专注于不同领域
- **知识边界**: 开发人员可以专精特定业务领域
- **代码审查**: 按领域进行代码审查更加高效

## 迁移指南

### 1. 导入路径更新
原有的导入路径需要更新为新的领域路径：

```java
// 旧路径
import com.example.teamdining.entity.TeamEntity;
import com.example.teamdining.model.Team;

// 新路径
import com.example.teamdining.domain.team.entity.TeamEntity;
import com.example.teamdining.domain.team.model.Team;
```

### 2. 服务层调整
应用服务层需要更新对领域模型的引用：

```java
// 更新Repository注入
@Autowired
private com.example.teamdining.domain.team.repository.TeamRepository teamRepository;

// 更新模型引用
import com.example.teamdining.domain.user.model.UserFeature;
import com.example.teamdining.domain.scoring.model.ScoreResult;
```

### 3. 配置更新
JPA实体扫描路径需要更新：

```java
@EntityScan("com.example.teamdining.domain.*.entity")
@EnableJpaRepositories("com.example.teamdining.domain.*.repository")
```

## 后续优化建议

1. **领域服务抽取**: 将复杂的业务逻辑从应用服务抽取到领域服务
2. **聚合根设计**: 为每个领域定义聚合根，确保数据一致性
3. **领域事件**: 引入领域事件机制，实现领域间的松耦合通信
4. **值对象优化**: 将一些基础类型封装为值对象，增强类型安全
5. **工厂模式**: 为复杂对象创建引入工厂模式，简化对象构建