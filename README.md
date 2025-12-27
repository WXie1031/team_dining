# 团餐推荐系统

一个基于 Spring Boot 和 React 的智能团餐推荐系统，支持完整的团队生命周期管理、多维度智能推荐、美团授权集成等功能。系统采用 DDD 架构设计，支持数据持久化、邀请链接机制、申请审批流程，为团队聚餐提供精准的餐厅推荐服务。

## ✨ 核心功能

-  **智能推荐**：基于多维度评分算法（口味、距离、消费、口碑、营业时间等），自动过滤不营业商户
-  **团队管理**：完整的团队生命周期管理（创建、邀请、申请、审批、解散），数据持久化存储
-  **邀请机制**：通过邀请链接邀请成员，支持美团授权自动加入（v9新增）
-  **美团授权**：集成美团账号授权，自动提取用户信息，支持订单数据爬取（v9新增）
-  **申请审批**：用户可申请加入团队，创建者审批申请（v9新增）
-  **商户数据**：支持从美团等平台爬取真实商户数据，异步刷新和定时更新
-  **地理位置**：自动获取用户位置，计算距离评分
-  **口味匹配**：多维口味向量（甜度、辣度、咸度）智能匹配
-  **监控告警**：完整的监控指标和告警机制（v8新增）
-  **重试机制**：自动重试失败请求，提高稳定性（v8新增）
-  **合规检查**：Robots.txt检查，遵守网站规则（v8新增）

## 🚀 快速开始

### 前置要求

- Java 17+
- Maven 3.6+
- MySQL 8.0+
- Redis

### 快速启动

1. **克隆项目**
   ```bash
   git clone <repository-url>
   cd team_dining
   ```

2. **配置数据库**
   - 创建数据库：`CREATE DATABASE teamdining CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;`
   - 修改 `src/main/resources/application.properties` 中的数据库连接信息

3. **配置环境变量（可选，推荐）**
   
   为了安全，建议将敏感信息配置为环境变量：
   ```bash
   # Linux/Mac
   export APP_GEOCODING_AMAP_KEY=your_key_here
   
   # Windows
   set APP_GEOCODING_AMAP_KEY=your_key_here
   ```

4. **启动服务**

   **Windows:**
   ```bash
   start.bat
   ```

   **Linux/Mac:**
   ```bash
   chmod +x start.sh
   ./start.sh
   ```

   **或使用 Maven:**
   ```bash
   mvn spring-boot:run
   ```

5. **验证服务**
   - 健康检查：http://localhost:206/actuator/health
   - 监控指标：http://localhost:206/actuator/metrics
   - 爬虫测试：http://localhost:206/api/merchants/test-crawler?city=上海

6. **启动前端（可选）**

   **开发模式**（推荐）：
   ```bash
   # Windows
   start-frontend.bat
   
   # Linux/Mac
   chmod +x start-frontend.sh
   ./start-frontend.sh
   
   # 或手动启动
   cd frontend
   npm install
   npm run dev
   ```
   
   访问前端：http://localhost:5173
   
   **生产模式**（构建后部署到 Spring Boot）：
   ```bash
   cd frontend
   npm install
   npm run build
   # 然后将 frontend/dist/* 复制到 src/main/resources/static/
   ```

详细启动步骤请参考：[快速启动指南](docs/QUICK_START.md)

## 📖 详细文档

- [快速启动指南](docs/QUICK_START.md) - 5分钟快速上手
- [前端部署指南](docs/FRONTEND_DEPLOYMENT.md) - 前端部署和运行说明
- [v9版本更新](docs/development%20-%20v9.md) - 最新版本功能说明（团队持久化、邀请链接、美团授权）
- [v8版本更新](docs/development%20-%20v8.md) - 监控告警、重试机制、合规检查
- [爬虫验证指南](docs/爬虫模块验证指南.md) - 爬虫模块测试和验证方法
- [部署指南](docs/DEPLOYMENT_GUIDE.md) - 完整的本地部署步骤
- [领域架构](docs/DOMAIN_STRUCTURE.md) - DDD架构说明
- [实际落地问题](docs/实际落地问题分析.md) - 生产环境问题分析

## 🏗️ 项目结构

```
src/main/java/com/example/teamdining/
├── controller/          # REST API 控制器
├── service/            # 应用服务层
│   ├── crawler/        # 爬虫服务（v8新增）
│   ├── alert/          # 告警服务（v8新增）
│   └── validator/      # 数据校验（v8新增）
├── domain/             # 领域层（DDD架构）
│   ├── team/           # 团队领域
│   ├── merchant/       # 商户领域
│   ├── user/           # 用户特征领域
│   ├── scoring/        # 评分领域
│   ├── crawler/        # 爬虫领域
│   └── common/         # 通用领域
├── config/             # 配置类
└── scheduler/          # 定时任务
```

## 🔧 配置说明

主要配置文件：`src/main/resources/application.properties`

### 基础配置
- **数据源类型**：`app.datasource.type=database`（或 `memory`）
- **服务器端口**：`server.port=206`
- **应用基础URL**：`app.base-url=http://localhost:206`（用于生成邀请链接）
- **数据库配置**：修改 MySQL 连接信息
- **Redis 配置**：默认 localhost:6379

### v9新增配置

#### 团队管理配置
```properties
app.base-url=http://localhost:206
app.invitation.expire-hours=168  # 邀请链接过期时间（小时，默认7天）
app.auth.session-expire-hours=1  # 授权会话过期时间（小时）
```

### v8新增配置

#### 告警配置
```properties
app.alert.enabled=true
app.alert.webhook.url=  # 钉钉、企业微信等Webhook地址
```

#### 爬虫重试配置
```properties
spring.retry.max-attempts=3
spring.retry.initial-interval=2000
```

#### 地理编码配置
```properties
app.geocoding.provider=amap  # amap/baidu/tencent
app.geocoding.amap.key=     # 从环境变量读取更安全
app.geocoding.quota.max-daily=300000
```

#### 爬虫配置
```properties
app.crawler.meituan.request-delay=2000
app.crawler.cookie.refresh-interval-hours=24
```

**⚠️ 安全提示**：敏感信息（API Key、Cookie）建议使用环境变量配置，不要直接写在配置文件中。

## 📝 API 接口

### 团队管理
- `POST /api/team` - 创建团队
- `GET /api/team/list` - 获取所有活跃团队（v9新增）
- `POST /api/team/{teamId}/invite` - 邀请成员
- `POST /api/team/{teamId}/invite/link` - 生成邀请链接（v9新增）
- `GET /api/team/invite/join?token=xxx` - 通过邀请链接加入（v9新增）
- `GET /api/team/{teamId}/users` - 获取团队成员
- `POST /api/team/{teamId}/apply` - 申请加入团队（v9新增）
- `GET /api/team/{teamId}/applications` - 获取待审批申请（v9新增）
- `POST /api/team/application/{applicationId}/review` - 审批申请（v9新增）
- `DELETE /api/team/{teamId}/member/{userId}` - 离开团队（v9新增）
- `DELETE /api/team/{teamId}/member/{targetUserId}/kick` - 踢掉成员（v9新增）
- `POST /api/team/{teamId}/dissolve` - 解散团队（v9新增）

### 授权流程（v9新增）
- `POST /api/auth/session` - 创建授权会话
- `GET /api/auth/session` - 获取授权会话
- `POST /api/auth/meituan` - 提交美团Cookie
- `POST /api/auth/order-consent` - 确认订单爬取
- `POST /api/auth/complete` - 完成授权并加入团队

### 商户推荐
- `GET /api/merchants` - 获取商户列表
- `POST /api/merchants/score` - 评分商户（自动过滤不营业商户）
- `POST /api/merchants/score/external` - 外部数据评分
- `GET /api/merchants/rank` - 排序结果（自动过滤不营业商户）
- `POST /api/merchants/filter` - 过滤商户
- `POST /api/merchants/refresh` - 刷新商户数据（异步）
- `GET /api/merchants/test-crawler` - 测试爬虫功能（调试用）

详细 API 文档请参考开发文档。

## 🛠️ 技术栈

### 核心框架
- **后端框架**：Spring Boot 3.2.4
- **前端框架**：React 18 + Vite 5
- **数据库**：MySQL 8.0
- **缓存**：Redis
- **ORM**：Spring Data JPA
- **构建工具**：Maven（后端）、npm（前端）
- **Java 版本**：17
- **Node.js 版本**：16+

### v9新增技术
- **美团授权**：Jsoup 解析美团页面，提取用户信息
- **会话管理**：基于数据库的授权会话管理
- **团队持久化**：JPA 实体和 Repository 模式

### v8新增技术
- **监控指标**：Micrometer（Prometheus集成）
- **重试机制**：Spring Retry
- **Web爬取**：Jsoup
- **地理编码**：高德/百度/腾讯地图API

### 架构特点
- **DDD架构**：领域驱动设计
- **分层架构**：Controller → Service → Domain → Repository
- **插件化数据源**：支持内存、数据库、爬虫等多种数据源
- **异步处理**：支持异步爬取和批量处理

## 📄 许可证

[添加许可证信息]

## 👥 贡献

欢迎提交 Issue 和 Pull Request！

