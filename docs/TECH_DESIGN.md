# 团餐推荐系统 技术设计文档

## 系统架构概述

### 技术栈
- **后端服务**: Java Spring Boot 3.2.4 + JDK 17
- **数据存储**: MySQL + Redis (缓存)
- **前端**: React 18 + Vite
- **数据爬取**: Jsoup + 定时任务
- **评分算法**: 内置Java实现 (未来可扩展Python服务)

### 架构模式
采用**领域驱动设计(DDD)**的分层架构：
- **表现层(Presentation)**: REST API控制器
- **应用层(Application)**: 业务服务编排
- **领域层(Domain)**: 核心业务逻辑和领域模型
- **基础设施层(Infrastructure)**: 数据持久化、外部服务

## 代码架构分层

### 1. 表现层 (Presentation Layer)
**位置**: `src/main/java/com/example/teamdining/controller/`
**职责**: 
- 处理HTTP请求响应
- 参数验证和格式转换
- API接口定义

**主要组件**:
- `TeamController`: 团队管理API
- `MerchantController`: 商户查询、评分、过滤API

### 2. 应用层 (Application Layer)  
**位置**: `src/main/java/com/example/teamdining/service/`
**职责**:
- 业务流程编排
- 跨领域协调
- 事务管理

**主要组件**:
- `TeamService`: 团队业务服务
- `MerchantService`: 商户业务服务  
- `UserFeatureService`: 用户特征服务
- `ScoringService`: 评分算法服务
- `CacheService`: 缓存服务

### 3. 领域层 (Domain Layer)
**位置**: `src/main/java/com/example/teamdining/domain/`
**职责**:
- 核心业务逻辑
- 领域模型定义
- 业务规则封装

### 4. 基础设施层 (Infrastructure Layer)
**位置**: 
- `src/main/java/com/example/teamdining/repository/`: 数据访问
- `src/main/java/com/example/teamdining/config/`: 配置管理
- `src/main/java/com/example/teamdining/scheduler/`: 定时任务

## 领域模型设计

### 团队领域 (Team Domain)
**位置**: `src/main/java/com/example/teamdining/domain/team/`

**核心实体**:
- `TeamEntity`: 团队实体
- `TeamMemberEntity`: 团队成员关系
- `Team`: 团队领域模型

**业务能力**:
- 团队创建与管理
- 成员邀请与管理
- 团队特征聚合

### 商户领域 (Merchant Domain)  
**位置**: `src/main/java/com/example/teamdining/domain/merchant/`

**核心实体**:
- `MerchantEntity`: 商户实体
- `Merchant`: 商户领域模型

**业务能力**:
- 商户信息管理
- 商户数据爬取
- 商户特征提取

### 用户特征领域 (User Feature Domain)
**位置**: `src/main/java/com/example/teamdining/domain/user/`

**核心实体**:
- `UserFeatureEntity`: 用户特征实体
- `UserVisitRecordEntity`: 用户访问记录
- `UserFeature`: 用户特征模型
- `TasteVector`: 口味向量模型

**业务能力**:
- 用户特征提取与更新
- 口味偏好分析
- 消费行为跟踪

### 评分领域 (Scoring Domain)
**位置**: `src/main/java/com/example/teamdining/domain/scoring/`

**核心模型**:
- `ScoreRequest`: 评分请求
- `ScoreResult`: 评分结果
- `FilterRequest`: 过滤请求

**业务能力**:
- 多维度评分算法
- 个性化推荐
- 智能过滤

### 数据爬取领域 (Crawler Domain)
**位置**: `src/main/java/com/example/teamdining/domain/crawler/`

**核心组件**:
- `MerchantCrawlerService`: 商户数据爬虫
- `UserFeatureCrawlerService`: 用户特征爬虫

**业务能力**:
- 外部数据源集成
- 数据清洗与标准化
- 增量更新策略

## 评分算法设计

### 算法架构
当前采用**Java内置评分引擎**，支持多维度加权评分：

### 评分维度与权重
```java
// 默认权重配置
weights.put("taste", 0.28);        // 口味匹配度
weights.put("distance", 0.22);     // 距离便利性  
weights.put("spend", 0.18);        // 消费匹配度
weights.put("tasteRating", 0.12);  // 口碑评分
weights.put("serviceRating", 0.12); // 服务评分
weights.put("businessHours", 0.06); // 营业时间匹配
weights.put("boredom", -0.08);     // 吃腻惩罚
```

### 核心算法实现

#### 1. 口味匹配算法
- **口味向量相似度**: 使用余弦相似度计算用户与商户的口味向量匹配度(权重70%)
- **菜系偏好匹配**: 计算用户菜系偏好与商户菜系标签的重叠度(权重30%)
- **多维口味向量**: 支持甜度、辣度、咸度等多维度口味特征

#### 2. 距离评分算法  
- **地理位置优先级**:
  1. 请求指定的集合点坐标(`originLocation`)
  2. 用户当前地理位置(`currentLat/currentLng`)  
  3. 用户常驻地址(`homeLat/homeLng`)
- **距离衰减函数**: 
  - ≤1km: 1.0分
  - ≤3km: 0.85分  
  - ≤5km: 0.7分
  - ≤10km: 0.4分
  - >10km: 0.1分

#### 3. 营业时间匹配
- **时间段解析**: 支持ISO格式(`2025-12-24T19:00/2025-12-24T21:00`)和简化格式(`19:00/21:00`)
- **匹配策略**:
  - 完全覆盖: 1.0分
  - 部分重叠: 0.6分  
  - 无重叠: 0.0分

#### 4. 吃腻惩罚机制
- **访问频次统计**: 统计用户30天内对同一商户的访问次数
- **惩罚策略**:
  - ≥2次: -0.5分
  - 1次: -0.2分
  - 0次: 无惩罚

### 扩展性设计
- **权重配置化**: 支持运行时调整各维度权重
- **算法插件化**: 预留Python服务接口，支持更复杂的ML算法
- **LLM增强**: 预留大模型调用接口，支持智能权重调优和推荐解释

## 数据模型设计

### 核心实体关系
```
Team (团队)
├── TeamMember (成员关系)
└── UserFeature (用户特征)
    └── UserVisitRecord (访问记录)

Merchant (商户)
├── 基础信息 (名称、位置、菜系)
├── 口味向量 (甜度、辣度、咸度)
├── 评分信息 (口碑、服务)
└── 营业信息 (时间、包间)
```

### 数据库表设计

#### 团队相关表
```sql
-- 团队表
CREATE TABLE team (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    creator_id VARCHAR(64) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- 团队成员表  
CREATE TABLE team_member (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    team_id VARCHAR(64) NOT NULL,
    user_id VARCHAR(64) NOT NULL,
    joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_team_user (team_id, user_id),
    INDEX idx_user_teams (user_id)
);
```

#### 用户特征表
```sql
CREATE TABLE user_feature (
    user_id VARCHAR(64) PRIMARY KEY,
    cuisine_prefs TEXT,           -- JSON: 菜系偏好列表
    taste_vector_json TEXT,       -- JSON: 口味向量
    avg_spend DECIMAL(10,2),      -- 平均消费
    location VARCHAR(128),        -- 地址描述
    current_lat DECIMAL(10,7),    -- 当前纬度
    current_lng DECIMAL(10,7),    -- 当前经度  
    home_lat DECIMAL(10,7),       -- 常驻纬度
    home_lng DECIMAL(10,7),       -- 常驻经度
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    last_crawled_at TIMESTAMP
);

-- 用户访问记录表
CREATE TABLE user_visit_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    merchant_id VARCHAR(64) NOT NULL,
    spend DECIMAL(10,2),
    visited_at TIMESTAMP NOT NULL,
    INDEX idx_user_recent (user_id, visited_at),
    INDEX idx_merchant_visits (merchant_id, visited_at)
);
```

#### 商户表
```sql  
CREATE TABLE merchant (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(256) NOT NULL,
    cuisine_tags TEXT,            -- JSON: 菜系标签列表
    taste_vector_json TEXT,       -- JSON: 口味向量
    price_avg DECIMAL(10,2),      -- 平均价格
    location VARCHAR(256),        -- 地址描述
    lat DECIMAL(10,7),           -- 纬度
    lng DECIMAL(10,7),           -- 经度
    taste_rating DECIMAL(3,2),    -- 口碑评分
    service_rating DECIMAL(3,2),  -- 服务评分
    open_hours VARCHAR(128),      -- 营业时间
    has_private_room BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    last_crawled_at TIMESTAMP,
    crawl_status ENUM('PENDING','SUCCESS','FAILED') DEFAULT 'PENDING',
    INDEX idx_location (location),
    INDEX idx_crawl_status (crawl_status)
);
```

## REST API接口设计

### 团队管理接口
```http
# 创建团队
POST /api/team
Content-Type: application/json
{
  "creatorId": "user123",
  "name": "周五聚餐团"
}

# 邀请成员入队
POST /api/team/{teamId}/invite  
Content-Type: application/json
{
  "inviteeId": "user456",
  "currentLat": 39.9042,      // 当前纬度(可选)
  "currentLng": 116.4074,     // 当前经度(可选)
  "tasteVector": {            // 口味向量(可选)
    "sweetness": 0.3,
    "spiciness": 0.8,
    "saltiness": 0.5
  }
}

# 获取团队成员
GET /api/team/{teamId}/users

# 获取团队成员特征
GET /api/team/{teamId}/users/features
```

### 商户查询接口
```http
# 查询商户列表(支持分页和过滤)
GET /api/merchants?page=1&size=20&city=北京&cuisine=川菜

# 商户评分接口
POST /api/merchants/score
Content-Type: application/json
{
  "teamId": "team123",
  "merchantIds": ["merchant1", "merchant2"],  // 可选，不传则对所有商户评分
  "timeSlot": "2025-12-24T19:00/2025-12-24T21:00",  // 可选，用餐时间段
  "originLocation": {         // 可选，集合点坐标
    "lat": 39.9042,
    "lng": 116.4074
  }
}

# 外部数据评分接口(支持自定义商户和用户数据)
POST /api/merchants/score/external
Content-Type: application/json
{
  "users": [...],           // 用户特征数组
  "merchants": [...],       // 商户信息数组
  "timeSlot": "19:00/21:00",
  "originLocation": {...}
}

# 获取排序结果
GET /api/merchants/rank?teamId=team123&merchantIds=merchant1,merchant2&timeSlot=19:00/21:00&originLat=39.9042&originLng=116.4074

# 商户过滤接口
POST /api/merchants/filter
Content-Type: application/json
{
  "teamId": "team123",
  "maxBudget": 200,           // 最大预算
  "maxDistanceKm": 5,         // 最大距离(公里)
  "avoidMerchants": ["merchant3"], // 排除商户
  "avoidCuisines": ["日料"],   // 排除菜系
  "needPrivateRoom": true,    // 需要包间
  "timeSlot": "19:00/21:00",  // 营业时间过滤
  "originLocation": {...}     // 距离计算起点
}

# 手动刷新商户数据
POST /api/merchants/refresh?city=北京&cuisine=川菜
```

### 响应格式示例
```json
// 评分结果
{
  "merchantId": "merchant123",
  "totalScore": 0.85,
  "factorScores": {
    "taste": 0.9,
    "distance": 0.8,
    "spend": 0.7,
    "tasteRating": 0.85,
    "serviceRating": 0.9,
    "businessHours": 1.0,
    "boredom": -0.2
  },
  "boredomRisk": false,
  "explanation": "综合评分基于口味匹配、距离便利性等多维度加权计算"
}
```

## 缓存与性能优化

### Redis缓存策略
```java
// 缓存层次结构
- user_features:{userId}           // 用户特征缓存，TTL: 1小时
- merchant_list:{city}:{cuisine}   // 商户列表缓存，TTL: 30分钟  
- distance_matrix:{lat}:{lng}      // 距离矩阵缓存，TTL: 24小时
- score_result:{teamId}:{merchantIds} // 评分结果缓存，TTL: 10分钟
```

### 性能优化措施
- **批量评分并行化**: 使用CompletableFuture并行计算多个商户评分
- **热门数据预加载**: 定时预加载热门城市和菜系的商户数据
- **增量更新**: 商户数据采用增量爬取和更新策略
- **分页查询**: 大数据量查询采用分页机制，避免内存溢出

## 数据爬取与更新策略

### 爬虫架构
```java
// 爬虫服务层次
MerchantCrawlerService          // 商户数据爬虫
├── 美团API适配器
├── 大众点评适配器  
└── 其他数据源适配器

UserFeatureCrawlerService       // 用户特征爬虫
├── 社交媒体数据分析
├── 消费记录分析
└── 口味偏好推断
```

### 更新策略
- **定时全量更新**: 每日凌晨2点执行全量商户数据更新
- **实时增量更新**: 用户入队时触发个人特征更新
- **按需手动更新**: 提供手动刷新接口，支持指定城市和菜系
- **失败重试机制**: 爬取失败的数据标记状态，支持重试

## 扩展性设计

### LLM集成预留接口
```java
// LLM服务接口设计
public interface LLMScoringService {
    /**
     * LLM增强评分
     * @param baseScores 基础评分结果
     * @param teamProfile 团队特征
     * @param context 上下文信息
     * @return 调优后的评分结果
     */
    LLMScoreResult enhanceScoring(List<ScoreResult> baseScores, 
                                  TeamProfile teamProfile, 
                                  ScoringContext context);
}
```

### LLM Prompt设计(ReAct模式)
```
You are an assistant that helps rank restaurants for a dining group.
Use ReAct: think step-by-step, note observations, then give final deltas.

[Context Guard]
- If context length reaches ~80% of model limit, first produce a concise summary of all prior facts (keep IDs, numbers, key weights), then continue reasoning using that summary.

[Inputs]
- Team profile: {{team_profile_json}}
- Merchant candidates: {{merchant_list_json}}
- Current weights (0-1): {{weights_json}}
- Scoring rules: taste match, distance, spend match, taste rating, service rating, "boredom" penalty if user recently visited merchant many times. Optional extras: room availability, time window fit.

[Constraints]
- Keep any weight adjustment within ±10% of given weights.
- Provide per-merchant rationale bullets (max 4, <30 words each).
- Do NOT hallucinate fields; only use provided data.

[ReAct Steps]
1) Reflect on key user taste clusters, spend levels, locations, recent repeats.
2) For each merchant, compute/estimate alignment vs clusters; note penalties.
3) Propose weight deltas (±10%) only if strongly justified; otherwise 0.
4) Output JSON:
{
 "weight_deltas": {"taste": x, "distance": y, ...},
 "merchants": [
   {"id": "...", "notes": ["...","..."], "boost": float in [-0.1,0.1]}
 ]
}
Then stop.
```

## 监控与可观测性

### 日志记录
- **请求链路追踪**: 使用traceId跟踪完整请求链路
- **业务指标记录**: 记录评分耗时、缓存命中率、爬虫成功率
- **异常监控**: 记录异常堆栈和业务上下文
- **LLM调用记录**: 记录prompt、response、token消耗(预留)

### 性能指标
```java
// 关键性能指标
- API响应时间: P50/P95/P99延迟
- 评分算法耗时: 单次评分平均耗时
- 缓存命中率: Redis缓存命中率
- 爬虫成功率: 数据爬取成功率
- 数据库连接池: 活跃连接数和等待队列
```

## 安全设计

### 认证授权
- **JWT Token**: 用户身份认证
- **团队权限校验**: 确保用户只能访问所属团队数据
- **API限流**: 防止恶意请求和爬虫攻击
- **数据脱敏**: 敏感信息加密存储

### 数据安全
- **SQL注入防护**: 使用参数化查询
- **XSS防护**: 输入输出过滤
- **HTTPS强制**: 所有API强制使用HTTPS
- **敏感数据加密**: 用户位置等敏感信息加密存储

## 部署架构

### 容器化部署
```yaml
# Docker Compose示例
version: '3.8'
services:
  app:
    image: team-dining:latest
    ports:
      - "8080:8080"
    environment:
      - SPRING_PROFILES_ACTIVE=prod
      - MYSQL_URL=jdbc:mysql://mysql:3306/teamdining
      - REDIS_URL=redis://redis:6379
    depends_on:
      - mysql
      - redis
      
  mysql:
    image: mysql:8.0
    environment:
      MYSQL_DATABASE: teamdining
      MYSQL_ROOT_PASSWORD: ${MYSQL_ROOT_PASSWORD}
    volumes:
      - mysql_data:/var/lib/mysql
      
  redis:
    image: redis:7-alpine
    volumes:
      - redis_data:/data

volumes:
  mysql_data:
  redis_data:
```

### 扩展部署
- **负载均衡**: 使用Nginx或API网关进行负载均衡
- **数据库集群**: MySQL主从复制，读写分离
- **Redis集群**: Redis Cluster模式，支持高可用
- **配置中心**: 使用Nacos或Apollo管理配置
- **服务监控**: 集成Prometheus + Grafana监控体系

## 未来扩展规划

### Python评分服务
- **微服务拆分**: 将评分算法独立为Python服务
- **机器学习增强**: 集成推荐算法和用户行为分析
- **实时特征工程**: 实时计算用户和商户特征向量

### 智能推荐
- **协同过滤**: 基于用户行为的协同过滤推荐
- **深度学习**: 使用神经网络进行个性化推荐
- **多臂老虎机**: A/B测试不同推荐策略效果

### 数据分析
- **用户画像**: 构建详细的用户消费和偏好画像
- **商户分析**: 分析商户受欢迎程度和特征
- **趋势预测**: 预测用餐趋势和热门商户

