# Development - v3 概览

## 概述

v3版本实现了数据库持久化存储，用户特征和商户数据都存储在数据库中。用户入队时自动触发用户特征爬虫并入库，商户数据通过定时任务或手动刷新进行更新。

## 主要变更

### 1. 数据库持久化

- **数据库技术栈**：Spring Data JPA + H2（开发环境）
- **实体设计**：
  - `UserFeatureEntity`：用户特征表
  - `UserVisitRecordEntity`：用户访问记录表
  - `MerchantEntity`：商户表
  - `TeamEntity`：团队表
  - `TeamMemberEntity`：团队成员关系表

### 2. 数据源切换

- **默认数据源**：数据库（`app.datasource.type=database`）
- **兼容性**：仍支持内存数据源（`app.datasource.type=memory`）

### 3. 用户特征管理

- **入队时自动爬取**：用户入队时，如果用户特征不存在或超过30天未更新，自动触发爬虫
- **异步处理**：爬虫操作异步执行，不阻塞入队流程
- **数据库存储**：所有用户特征存储在数据库中

### 4. 商户数据管理

- **定时更新**：每天凌晨2点自动更新商户数据（可配置）
- **手动刷新**：提供 `POST /api/merchants/refresh` 接口手动触发刷新
- **数据库存储**：所有商户数据存储在数据库中

## 新增接口

### POST `/api/merchants/refresh`

手动刷新商户数据。

**请求参数**：
- `city` (可选): 城市名称
- `cuisine` (可选): 菜系名称

**响应示例**：
```json
{
  "status": "started",
  "message": "商户数据刷新任务已启动",
  "city": "上海",
  "cuisine": "川菜"
}
```

## 增强接口

### POST `/api/team/{teamId}/invite`（增强）

入队时自动触发用户特征爬虫。

**流程**：
1. 检查用户是否已在团队中
2. 添加团队成员关系
3. 异步触发用户特征爬虫（如果不存在或需要更新）
4. 返回团队信息

## 配置说明

### application.properties

```properties
# 数据源类型（database/memory）
app.datasource.type=database

# 数据库配置
spring.datasource.url=jdbc:h2:mem:teamdining
spring.datasource.driver-class-name=org.h2.Driver
spring.jpa.hibernate.ddl-auto=update

# 爬虫配置
app.crawler.user-feature.enabled=true
app.crawler.user-feature.update-interval-days=30
app.crawler.merchant.enabled=true
app.crawler.merchant.schedule-cron=0 0 2 * * ?  # 每天凌晨2点
```

## 核心服务

### UserFeatureService

- `getUserFeature(String userId)`: 从数据库获取用户特征
- `getUserFeatures(List<String> userIds)`: 批量获取用户特征
- `ensureUserFeature(String userId, boolean forceUpdate)`: 确保用户特征存在（异步）
- `crawlAndSaveUserFeature(String userId)`: 爬取并保存用户特征

### MerchantService

- `getMerchantsByIds(List<String> ids)`: 从数据库获取商户
- `filterMerchants(String city, String cuisine)`: 过滤商户
- `refreshMerchants(String city, String cuisine)`: 手动刷新商户数据（异步）
- `scheduledUpdateMerchants()`: 定时更新商户数据（异步）

### TeamService

- `createTeam(String name, String creatorId)`: 创建团队
- `inviteMember(String teamId, String inviteeId)`: 邀请用户入队（自动触发爬虫）

## 定时任务

### MerchantCrawlScheduler

- **执行时间**：每天凌晨2点（可配置）
- **功能**：自动更新需要更新的商户数据
- **更新条件**：
  - 爬取状态为 `PENDING`
  - 或最后爬取时间超过1天

## 数据流程

### 用户入队流程

```
POST /api/team/{teamId}/invite
  ↓
TeamService.inviteMember()
  ↓
检查用户是否已在团队中
  ↓
添加团队成员关系（数据库）
  ↓
异步触发用户特征爬虫
  ↓
UserFeatureService.ensureUserFeature()
  ↓
检查是否需要爬取
  ↓
需要 → 爬取 → 保存到数据库
  ↓
返回团队信息
```

### 获取用户特征流程

```
GET /api/team/{teamId}/users/features
  ↓
DatabaseUserFeatureDataSource.getFeaturesForTeam()
  ↓
查询团队成员（数据库）
  ↓
批量查询用户特征（数据库）
  ↓
返回特征列表
```

### 商户数据更新流程

#### 定时更新
```
定时任务触发（每天凌晨2点）
  ↓
MerchantCrawlScheduler.scheduledUpdateMerchants()
  ↓
查询需要更新的商户（数据库）
  ↓
批量爬取商户数据
  ↓
更新数据库
```

#### 手动刷新
```
POST /api/merchants/refresh
  ↓
MerchantService.refreshMerchants()（异步）
  ↓
爬取商户数据
  ↓
保存到数据库
```

## 数据库表结构

详见 `docs/数据库设计与实现方案.md`

## 运行与调试

### 启动应用

```bash
mvn spring-boot:run
```

### 访问H2控制台

- URL: `http://localhost:8080/h2-console`
- JDBC URL: `jdbc:h2:mem:teamdining`
- 用户名: `sa`
- 密码: （空）

### 测试流程

1. **创建团队**
   ```bash
   curl -X POST http://localhost:8080/api/team \
     -H "Content-Type: application/json" \
     -d '{"name":"测试团队","creatorId":"u1"}'
   ```

2. **邀请用户入队**（自动触发爬虫）
   ```bash
   curl -X POST http://localhost:8080/api/team/{teamId}/invite \
     -H "Content-Type: application/json" \
     -d '{"inviteeId":"u2"}'
   ```

3. **手动刷新商户数据**
   ```bash
   curl -X POST "http://localhost:8080/api/merchants/refresh?city=上海&cuisine=川菜"
   ```

4. **获取用户特征**
   ```bash
   curl http://localhost:8080/api/team/{teamId}/users/features
   ```

## 后续优化建议

1. **缓存层**：添加Redis缓存，提高查询性能
2. **消息队列**：使用消息队列处理爬虫任务，避免并发问题
3. **数据同步状态**：完善爬取状态管理，支持重试机制
4. **监控告警**：添加爬虫成功率和数据库性能监控
5. **生产环境数据库**：切换到MySQL或PostgreSQL

## 注意事项

1. **爬虫实现**：当前爬虫服务为示例框架，需要根据实际目标网站调整
2. **数据更新频率**：用户特征默认30天更新一次，商户数据每天更新
3. **异步处理**：爬虫操作都是异步的，不会阻塞主流程
4. **数据库选择**：开发环境使用H2内存数据库，生产环境建议使用MySQL或PostgreSQL

