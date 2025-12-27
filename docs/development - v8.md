# Development - v8 概览

## 概述

v8版本专注于解决实际生产环境中的关键问题，大幅提升了系统的稳定性、可观测性和合规性。本版本实现了高优先级和中优先级的改进，确保系统能够稳定运行在生产环境。

## 主要变更

### 1. 爬虫稳定性增强  **高优先级**

#### 1.1 重试机制
- **实现**：集成Spring Retry框架
- **功能**：
  - 网络错误自动重试（最多3次）
  - 指数退避策略（初始2秒，倍数2.0）
  - 区分错误类型，不同错误采用不同策略
- **错误类型**：
  - `NETWORK_ERROR`：网络错误，可重试
  - `PARSE_ERROR`：解析错误，可能需要调整选择器
  - `BLOCKED`：被封禁，需要更换IP或等待
  - `NOT_FOUND`：数据不存在
  - `CAPTCHA_REQUIRED`：验证码要求
- **配置**：
  ```properties
  spring.retry.max-attempts=3
  spring.retry.initial-interval=2000
  spring.retry.multiplier=2.0
  ```

#### 1.2 反爬虫机制增强
- **User-Agent池**：`UserAgentPool`服务
  - 提供12+种真实浏览器User-Agent
  - 随机选择，模拟真实用户
- **Cookie管理**：`CookieManager`服务
  - Cookie过期检查
  - 自动刷新提醒
  - Cookie有效性验证
- **请求头增强**：
  - 完整的浏览器请求头
  - Referer和Origin设置
  - Accept-Language等国际化支持

#### 1.3 合规性检查
- **Robots.txt检查**：`RobotsTxtChecker`服务
  - 自动解析robots.txt
  - 检查URL是否允许爬取
  - 缓存解析结果，提高效率
  - 默认允许（但记录警告）

### 2. 监控和可观测性  **高优先级**

#### 2.1 监控指标
- **实现**：集成Micrometer
- **指标类型**：
  - 成功/失败计数器
  - 按错误类型统计
  - 爬取耗时计时器
  - 成功率/失败率计算
- **指标名称**：
  - `crawler.requests.success`：成功请求数
  - `crawler.requests.failure`：失败请求数
  - `crawler.errors.blocked`：被封禁次数
  - `crawler.errors.parse`：解析错误次数
  - `crawler.errors.network`：网络错误次数
  - `crawler.request.duration`：请求耗时

#### 2.2 告警机制
- **实现**：`AlertService`服务
- **告警级别**：
  - `INFO`：信息级别
  - `WARNING`：警告级别
  - `CRITICAL`：严重级别
- **告警方式**：
  - 日志记录（所有级别）
  - Webhook通知（钉钉、企业微信等）
  - 邮件通知（可选）
- **防重复**：相同消息5分钟内不重复发送
- **告警规则**：
  - 爬虫失败率 > 30%：CRITICAL
  - API配额使用率 > 80%：WARNING
  - 解析成功率 < 50%：WARNING

### 3. API配额管理  **高优先级**

#### 3.1 地理编码配额管理
- **实现**：`GeocodingQuotaManager`服务
- **功能**：
  - 每日配额限制（默认30万次）
  - 配额使用率监控
  - 自动每日重置
  - 配额不足告警
- **配置**：
  ```properties
  app.geocoding.quota.max-daily=300000
  app.geocoding.quota.warning-threshold=0.8
  ```

### 4. 数据质量保障  **中优先级**

#### 4.1 数据校验
- **实现**：`MerchantValidator`服务
- **校验内容**：
  - 必填字段检查（ID、名称）
  - 可选字段警告（地址、坐标、价格等）
  - 坐标范围验证（中国范围）
  - 数据完整性检查
- **返回结果**：
  - `errors`：错误列表（数据无效）
  - `warnings`：警告列表（数据不完整）

#### 4.2 错误处理增强
- **详细错误日志**：
  - 记录merchantId、URL、错误类型、状态码
  - 完整的异常堆栈
  - 错误上下文信息
- **错误分类统计**：
  - 按错误类型分类
  - 错误频率统计
  - 错误趋势分析

### 5. 性能和扩展性  **中优先级**

#### 5.1 并发爬取
- **实现**：线程池配置
- **配置**：
  - 核心线程数：5
  - 最大线程数：10
  - 队列容量：100
- **异步处理**：
  - `@Async`注解支持
  - `CompletableFuture`异步返回
  - 非阻塞处理

#### 5.2 限流保护
- **地理编码限流**：
  - 配额检查
  - 请求队列
  - 限流告警

### 6. 安全增强  **高优先级**

#### 6.1 敏感信息管理
- **环境变量支持**：
  - API Key从环境变量读取
  - Cookie从环境变量读取
  - 配置文件不包含敏感信息
- **建议**：
  - 使用`.env`文件（不提交到仓库）
  - 使用密钥管理服务（如Vault）
  - 配置文件加密

#### 6.2 Cookie安全
- **Cookie管理**：
  - 过期检查
  - 有效性验证
  - 自动刷新提醒

## 新增服务类

### 核心服务
1. **CrawlErrorType**：错误类型枚举
2. **CrawlerMetrics**：监控指标服务
3. **AlertService**：告警服务
4. **RobotsTxtChecker**：Robots.txt检查服务
5. **GeocodingQuotaManager**：地理编码配额管理
6. **CookieManager**：Cookie管理服务
7. **UserAgentPool**：User-Agent池
8. **MerchantValidator**：商户数据校验器

### 配置类
1. **CrawlerConfig**：爬虫配置（线程池、重试等）

## 配置项变更

### 新增配置
```properties
# 告警配置
app.alert.enabled=true
app.alert.webhook.url=
app.alert.email.enabled=false
app.alert.email.recipients=

# 爬虫重试配置
spring.retry.max-attempts=3
spring.retry.initial-interval=2000
spring.retry.multiplier=2.0
spring.retry.max-interval=10000

# 地理编码配额配置
app.geocoding.quota.max-daily=300000
app.geocoding.quota.warning-threshold=0.8

# Cookie管理配置
app.crawler.cookie.refresh-interval-hours=24
```

## 依赖变更

### 新增依赖
```xml
<!-- Micrometer for metrics -->
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-core</artifactId>
</dependency>

<!-- Spring Retry -->
<dependency>
    <groupId>org.springframework.retry</groupId>
    <artifactId>spring-retry</artifactId>
</dependency>

<dependency>
    <groupId>org.springframework</groupId>
    <artifactId>spring-aspects</artifactId>
</dependency>
```

## 使用示例

### 1. 监控指标查询
```java
@Autowired
private CrawlerMetrics crawlerMetrics;

// 记录成功
crawlerMetrics.recordSuccess();

// 记录错误
crawlerMetrics.recordError(CrawlErrorType.NETWORK_ERROR);

// 获取成功率
double successRate = crawlerMetrics.getSuccessRate();
```

### 2. 告警发送
```java
@Autowired
private AlertService alertService;

// 发送告警
alertService.sendAlert("爬虫失败率过高", AlertService.AlertLevel.CRITICAL);
```

### 3. Robots.txt检查
```java
@Autowired
private RobotsTxtChecker robotsTxtChecker;

// 检查是否允许爬取
boolean allowed = robotsTxtChecker.isAllowed(url, userAgent);
```

### 4. 配额管理
```java
@Autowired
private GeocodingQuotaManager quotaManager;

// 检查是否可以请求
if (quotaManager.canMakeRequest()) {
    quotaManager.recordRequest();
    // 执行地理编码
}
```

### 5. 数据校验
```java
@Autowired
private MerchantValidator validator;

// 校验商户数据
ValidationResult result = validator.validate(merchant);
if (!result.isValid()) {
    // 处理错误
    result.getErrors().forEach(error -> logger.error(error));
}
```

## 监控和告警

### 监控指标
- 爬虫成功率/失败率
- 各类型错误统计
- 请求耗时分布
- API配额使用率

### 告警规则
1. **爬虫失败率 > 30%**：CRITICAL级别告警
2. **API配额使用率 > 80%**：WARNING级别告警
3. **解析成功率 < 50%**：WARNING级别告警
4. **连续失败 > 10次**：CRITICAL级别告警

### 告警通知
- 日志记录（所有级别）
- Webhook通知（WARNING和CRITICAL）
- 邮件通知（可选，CRITICAL）

## 最佳实践

### 1. 环境变量配置
```bash
# .env文件（不提交到仓库）
export APP_GEOCODING_AMAP_KEY=your_key_here
export APP_CRAWLER_MEITUAN_USER_COOKIE=your_cookie_here
```

### 2. 监控告警设置
- 配置Webhook URL（钉钉、企业微信等）
- 设置合理的告警阈值
- 定期检查告警历史

### 3. 配额管理
- 根据实际使用情况调整配额
- 监控配额使用率
- 设置合理的警告阈值

### 4. 错误处理
- 区分错误类型，采取不同策略
- 记录详细错误日志
- 定期分析错误趋势

## 待实现功能（后续版本）

### 高优先级
1. ✅ 反爬虫机制增强 - **已完成**
2. ✅ 重试机制 - **已完成**
3. ✅ API配额管理 - **已完成**
4. ✅ 监控指标 - **已完成**
5. ✅ 告警机制 - **已完成**
6. ✅ 合规性检查 - **已完成**
7. ⚠️ 敏感信息加密存储 - **部分完成**（支持环境变量，待实现加密）

### 中优先级
1. ✅ 数据校验 - **已完成**
2. ✅ 错误处理增强 - **已完成**
3. ✅ 并发爬取 - **已完成**
4. ✅ 限流保护 - **已完成**
5. ✅ Cookie管理 - **已完成**
6. ⚠️ 选择器配置化 - **待实现**（建议v9实现）
7. ⚠️ 地址标准化 - **待实现**（建议v9实现）
8. ⚠️ 增量更新机制 - **待实现**（建议v9实现）

## 升级指南

### 从v7升级到v8

1. **更新依赖**：
   ```bash
   mvn clean install
   ```

2. **更新配置**：
   - 添加新的配置项到`application.properties`
   - 配置告警Webhook URL（可选）
   - 配置地理编码配额限制

3. **环境变量设置**：
   - 将敏感信息移到环境变量
   - 更新`.env`文件（不提交到仓库）

4. **监控配置**：
   - 配置Prometheus（如果使用）
   - 设置告警规则
   - 配置通知渠道

5. **测试验证**：
   - 验证重试机制
   - 验证监控指标
   - 验证告警功能

## 性能影响

### 正面影响
- 重试机制提高成功率
- 并发爬取提高效率
- 监控指标帮助优化

### 需要注意
- 重试会增加请求次数
- 监控指标有轻微性能开销
- 告警检查有定时任务开销

## 总结

v8版本大幅提升了系统的生产就绪度，解决了实际落地中的关键问题：

1. **稳定性**：重试机制、错误处理、数据校验
2. **可观测性**：监控指标、告警机制
3. **合规性**：Robots.txt检查、请求频率控制
4. **安全性**：敏感信息管理、Cookie管理
5. **性能**：并发爬取、限流保护

系统现在具备了在生产环境稳定运行的基础能力。

