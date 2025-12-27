# Development - v4 概览

## 概述

v4版本实现了以下重要改进：
1. **引入Redis缓存**：提高查询性能
2. **切换到MySQL数据库**：开发和生产环境统一使用MySQL
3. **地理位置实时获取**：用户入队时获取当前地理位置，不再通过爬虫获取
4. **多维口味向量**：使用甜度、辣度、咸度的多维向量表示口味偏好，通过余弦相似度计算匹配度

## 主要变更

### 1. Redis缓存

- **缓存策略**：
  - 用户特征：TTL 1小时
  - 商户数据：TTL 30分钟
  - 团队特征列表：TTL 30分钟
- **缓存服务**：`CacheService`
- **自动缓存**：数据源自动使用缓存，查询时先查缓存，未命中再查数据库

### 2. MySQL数据库

- **统一数据库**：开发和生产环境都使用MySQL
- **配置**：通过 `application.properties` 配置数据库连接
- **迁移**：从H2迁移到MySQL，需要创建数据库

### 3. 地理位置实时获取

- **入队时获取**：用户入队时，前端传递当前地理位置（经纬度）
- **存储字段**：
  - `currentLat` / `currentLng`：当前地理位置（入队时获取）
  - `homeLat` / `homeLng`：常驻位置（可选）
- **优先级**：距离计算时优先使用 `currentLat/currentLng`，其次使用 `homeLat/homeLng`

### 4. 多维口味向量

- **TasteVector模型**：
  - `sweetness`：甜度偏好 (0.0 - 1.0)
  - `spiciness`：辣度偏好 (0.0 - 1.0)
  - `saltiness`：咸度偏好 (0.0 - 1.0)
- **匹配算法**：使用余弦相似度计算用户和商户的口味匹配度
- **评分权重**：
  - 口味向量匹配度：70%
  - 菜系偏好匹配度：30%

## 数据模型变更

### UserFeature

**新增字段**：
- `tasteVector`：口味向量（替代 `tasteProfile`）
- `currentLat` / `currentLng`：当前地理位置

**废弃字段**：
- `tasteProfile`：已废弃，保留用于兼容

### Merchant

**新增字段**：
- `tasteVector`：商户口味向量

### InviteRequest

**新增请求模型**：
```json
{
  "inviteeId": "u1",
  "currentLat": 31.2304,
  "currentLng": 121.4737,
  "tasteVector": {
    "sweetness": 0.6,
    "spiciness": 0.8,
    "saltiness": 0.5
  }
}
```

## 接口变更

### POST `/api/team/{teamId}/invite`（增强）

**请求体变更**：
- 原来：`{"inviteeId": "u1"}`
- 现在：`{"inviteeId": "u1", "currentLat": 31.2304, "currentLng": 121.4737, "tasteVector": {...}}`

**功能增强**：
- 接收用户当前地理位置
- 接收用户口味向量（可选）
- 自动保存到数据库

## 评分算法改进

### 口味匹配度计算

**旧算法**：
- 基于菜系标签重叠度
- 简单的spicy/sweet/salty判断

**新算法**：
1. **余弦相似度计算**（权重70%）
   ```java
   cosineSimilarity = (userVector · merchantVector) / (|userVector| * |merchantVector|)
   ```
2. **菜系偏好匹配**（权重30%）
   - 基于菜系标签重叠度

**优势**：
- 更精确的口味匹配
- 支持多维口味偏好
- 考虑用户对甜、辣、咸的综合偏好

## 配置说明

### application.properties

```properties
# 数据库配置（MySQL）
spring.datasource.url=jdbc:mysql://localhost:3306/teamdining?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai
spring.datasource.username=root
spring.datasource.password=root

# Redis配置
spring.data.redis.host=localhost
spring.data.redis.port=6379
spring.data.redis.password=
spring.data.redis.database=0

# 缓存TTL配置
app.cache.user-feature.ttl=3600  # 1小时
app.cache.merchant.ttl=1800      # 30分钟
app.cache.team-features.ttl=1800 # 30分钟
```

## 数据库初始化

### 创建数据库

```sql
CREATE DATABASE teamdining CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### 表结构

表结构由JPA自动创建（`spring.jpa.hibernate.ddl-auto=update`），主要表：
- `user_feature`：用户特征表（新增 `taste_vector_json`、`current_lat`、`current_lng` 字段）
- `merchant`：商户表（新增 `taste_vector_json` 字段）
- `team`、`team_member`、`user_visit_record`：其他表保持不变

## 使用示例

### 1. 用户入队（带地理位置和口味向量）

```bash
curl -X POST http://localhost:8080/api/team/{teamId}/invite \
  -H "Content-Type: application/json" \
  -d '{
    "inviteeId": "u1",
    "currentLat": 31.2304,
    "currentLng": 121.4737,
    "tasteVector": {
      "sweetness": 0.6,
      "spiciness": 0.8,
      "saltiness": 0.5
    }
  }'
```

### 2. 获取团队用户特征

```bash
curl http://localhost:8080/api/team/{teamId}/users/features
```

**响应示例**：
```json
[
  {
    "userId": "u1",
    "tasteVector": {
      "sweetness": 0.6,
      "spiciness": 0.8,
      "saltiness": 0.5
    },
    "currentLat": 31.2304,
    "currentLng": 121.4737,
    "avgSpend": 120.0,
    "cuisinePrefs": ["Sichuan", "BBQ"]
  }
]
```

### 3. 商户评分

评分时会自动使用余弦相似度计算口味匹配度。

## 性能优化

### 缓存命中率

- **用户特征缓存**：减少数据库查询，提高响应速度
- **商户数据缓存**：热门商户数据缓存，减少数据库压力
- **团队特征列表缓存**：批量查询时使用缓存

### 查询优化

- **批量查询**：用户特征批量查询，减少数据库往返
- **缓存优先**：查询时先查缓存，未命中再查数据库

## 迁移指南

### 从v3迁移到v4

1. **数据库迁移**：
   - 创建MySQL数据库
   - 更新 `application.properties` 中的数据库配置
   - 启动应用，JPA会自动创建/更新表结构

2. **Redis配置**：
   - 安装并启动Redis
   - 更新 `application.properties` 中的Redis配置

3. **前端更新**：
   - 更新入队接口，传递 `currentLat`、`currentLng`、`tasteVector`
   - 使用浏览器Geolocation API获取用户当前位置

4. **数据迁移**：
   - 如果已有数据，需要迁移到新表结构
   - 口味向量数据需要从旧的 `tasteProfile` 转换

## 注意事项

1. **地理位置获取**：
   - 前端需要使用浏览器Geolocation API获取用户位置
   - 需要用户授权地理位置权限
   - 如果无法获取，可以回退到常驻位置

2. **口味向量初始化**：
   - 如果用户没有提供口味向量，系统会从爬虫获取或使用默认值
   - 默认值：中等偏好 (0.5, 0.5, 0.5)

3. **缓存一致性**：
   - 数据更新时会自动清除相关缓存
   - 缓存TTL可以根据实际需求调整

4. **MySQL配置**：
   - 确保MySQL服务已启动
   - 确保数据库用户有足够的权限
   - 建议使用UTF8MB4字符集

## 后续优化建议

1. **地理位置服务**：
   - 集成地图API（如高德、百度地图）进行地址解析
   - 支持地址到经纬度的转换

2. **口味向量学习**：
   - 基于用户历史消费数据学习口味偏好
   - 使用机器学习模型优化口味向量

3. **缓存策略优化**：
   - 实现缓存预热
   - 支持分布式缓存（Redis Cluster）

4. **性能监控**：
   - 监控缓存命中率
   - 监控数据库查询性能
   - 监控接口响应时间

