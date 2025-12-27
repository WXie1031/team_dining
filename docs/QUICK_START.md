# 快速启动清单

## ✅ 环境检查（5分钟）

### 1. Java 17
```bash
java -version
# 应显示：java version "17.x.x"
```

### 2. Maven
```bash
mvn -version
# 应显示：Apache Maven 3.x.x
```

### 3. MySQL
```bash
mysql -u root -p
# 输入密码，应能连接成功
```

创建数据库（可选，SQL文件会自动创建）：
```sql
CREATE DATABASE teamdining CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

**或者使用初始化脚本自动创建：**
```powershell
# Windows PowerShell
.\init-database.ps1

# Linux/Mac
chmod +x init-database.sh
./init-database.sh
```

### 4. Redis
```bash
redis-cli ping
# 应返回：PONG
```

如果未安装 Redis：
- **Windows**: 下载 https://github.com/microsoftarchive/redis/releases
- **Docker**: `docker run -d -p 6379:6379 --name redis redis:latest`

---

## 🚀 启动步骤（4步）

### 步骤1：配置数据库密码

编辑 `src/main/resources/application.properties`：
```properties
spring.datasource.password=你的MySQL密码
```

### 步骤3：配置环境变量（可选，推荐）

为了安全，建议将敏感信息配置为环境变量：

**Linux/Mac:**
```bash
# 创建 .env 文件（不提交到仓库）
export APP_GEOCODING_AMAP_KEY=your_amap_key_here
export APP_CRAWLER_MEITUAN_USER_COOKIE=your_cookie_here
```

**Windows:**
```cmd
# 在系统环境变量中设置，或在命令行中设置
set APP_GEOCODING_AMAP_KEY=your_amap_key_here
set APP_CRAWLER_MEITUAN_USER_COOKIE=your_cookie_here
```

或者在 `application.properties` 中直接配置（不推荐用于生产环境）：
```properties
# 地理编码API Key（可选，用于地址转坐标）
app.geocoding.amap.key=your_key_here

# 美团用户Cookie（可选，用于爬取用户订单）
app.crawler.meituan.user.cookie=your_cookie_here
```

### 步骤4：启动服务

**Windows:**
```bash
start.bat
```

**Linux/Mac:**
```bash
chmod +x start.sh
./start.sh
```

**或直接使用 Maven:**
```bash
mvn spring-boot:run
```

### 步骤5：验证

访问：http://localhost:8080/actuator/health

应返回：
```json
{"status":"UP"}
```

**其他监控端点：**
- 健康检查：http://localhost:8080/actuator/health
- 应用信息：http://localhost:8080/actuator/info
- 指标数据：http://localhost:8080/actuator/metrics

---

## 🎯 测试 API

### 创建团队
```bash
curl -X POST http://localhost:8080/api/team \
  -H "Content-Type: application/json" \
  -d '{"name":"测试团队","creatorId":"user1"}'
```

### 获取商户列表
```bash
curl http://localhost:8080/api/merchants
```

### 获取商户评分（需要先创建团队并邀请成员）
```bash
curl -X POST http://localhost:8080/api/merchants/score \
  -H "Content-Type: application/json" \
  -d '{"teamId":"测试团队","originLat":39.9,"originLng":116.3}'
```

---

## ⚙️ 可选配置

### 地理编码API配置（用于地址转坐标）

如果需要使用真实的地理编码功能，需要申请API Key：

1. **高德地图**（推荐）：
   - 申请地址：https://console.amap.com/dev/key/app
   - 配置：`app.geocoding.amap.key=your_key`

2. **百度地图**：
   - 申请地址：https://lbsyun.baidu.com/apiconsole/key
   - 配置：`app.geocoding.baidu.key=your_key`

3. **腾讯地图**：
   - 申请地址：https://lbs.qq.com/dev/console/key/manage
   - 配置：`app.geocoding.tencent.key=your_key`

### 告警配置（可选）

如果需要接收系统告警通知：

```properties
# 启用告警
app.alert.enabled=true

# Webhook通知（钉钉、企业微信等）
app.alert.webhook.url=https://your-webhook-url

# 邮件通知（可选）
app.alert.email.enabled=true
app.alert.email.recipients=admin@example.com
```

### 爬虫配置（可选）

```properties
# 请求延迟（毫秒），避免请求过快被封
app.crawler.meituan.request-delay=2000

# 地理编码配额（每日最大调用次数）
app.geocoding.quota.max-daily=300000
```

---

## ❌ 常见问题

### 端口被占用
修改 `application.properties`：
```properties
server.port=8081
```

### MySQL 连接失败
1. 检查 MySQL 服务是否启动
2. 验证数据库密码是否正确
3. 确认数据库 `teamdining` 已创建
4. 检查防火墙设置

### Redis 连接失败
1. 启动 Redis：`redis-server.exe`（Windows）或 `docker start redis`（Docker）
2. 验证：`redis-cli ping`
3. 检查 Redis 配置中的 host 和 port

### 地理编码API调用失败
1. 检查 API Key 是否正确配置
2. 验证 API Key 是否有效（未过期、未超限）
3. 查看日志了解具体错误信息
4. 检查网络连接

### 爬虫功能不工作
1. 检查网络连接
2. 验证目标网站是否可访问
3. 查看日志了解具体错误
4. 检查 Cookie 是否有效（如果使用用户订单爬取）

---

## 📚 详细文档

- **完整部署指南**：[DEPLOYMENT_GUIDE.md](DEPLOYMENT_GUIDE.md)
- **v8版本更新**：[development - v8.md](development%20-%20v8.md)
- **领域架构说明**：[DOMAIN_STRUCTURE.md](DOMAIN_STRUCTURE.md)
- **实际落地问题**：[实际落地问题分析.md](实际落地问题分析.md)

