# 团餐推荐系统 - 本地部署指南

本文档详细说明如何在本机（Windows）上运行整个团餐推荐系统服务。

## 📋 前置要求

### 必需软件

1. **Java 17+**
   - 下载地址：https://www.oracle.com/java/technologies/downloads/#java17
   - 或使用 OpenJDK：https://adoptium.net/
   - 验证安装：`java -version`

2. **Maven 3.6+**
   - 下载地址：https://maven.apache.org/download.cgi
   - 验证安装：`mvn -version`

3. **MySQL 8.0+**
   - 下载地址：https://dev.mysql.com/downloads/mysql/
   - 或使用 MySQL Installer for Windows

4. **Redis**
   - Windows版本：https://github.com/microsoftarchive/redis/releases
   - 或使用 WSL2 安装 Linux 版本
   - 或使用 Docker 运行 Redis

### 可选软件

- **IDE**：IntelliJ IDEA / Eclipse / VS Code
- **数据库管理工具**：MySQL Workbench / DBeaver / Navicat
- **Redis 管理工具**：Redis Desktop Manager / Another Redis Desktop Manager

---

## 🚀 部署步骤

### 第一步：环境准备

#### 1.1 安装 Java 17

1. 下载并安装 JDK 17
2. 配置环境变量：
   - `JAVA_HOME`：指向 JDK 安装目录（如 `C:\Program Files\Java\jdk-17`）
   - 将 `%JAVA_HOME%\bin` 添加到 `PATH`
3. 验证：
   ```bash
   java -version
   # 应显示 java version "17.x.x"
   ```

#### 1.2 安装 Maven

1. 下载 Maven 并解压到目录（如 `C:\Program Files\Apache\maven`）
2. 配置环境变量：
   - `MAVEN_HOME`：指向 Maven 安装目录
   - 将 `%MAVEN_HOME%\bin` 添加到 `PATH`
3. 验证：
   ```bash
   mvn -version
   ```

#### 1.3 安装 MySQL

1. 下载并安装 MySQL 8.0+
2. 安装过程中设置 root 密码（建议使用 `root`，或记住你设置的密码）
3. 启动 MySQL 服务：
   ```bash
   # 方式1：使用服务管理器
   # Win + R -> services.msc -> 找到 MySQL 服务 -> 启动
   
   # 方式2：使用命令行（以管理员身份运行）
   net start MySQL80
   ```
4. 验证：
   ```bash
   mysql -u root -p
   # 输入密码，应能成功连接
   ```

#### 1.4 安装 Redis

**方式1：使用 Windows 版本（推荐用于开发）**

1. 下载 Redis for Windows：https://github.com/microsoftarchive/redis/releases
2. 解压并运行 `redis-server.exe`
3. 验证：
   ```bash
   redis-cli ping
   # 应返回 PONG
   ```

**方式2：使用 Docker（推荐）**

```bash
docker run -d -p 6379:6379 --name redis redis:latest
```

**方式3：使用 WSL2**

```bash
# 在 WSL2 中安装
sudo apt-get update
sudo apt-get install redis-server
sudo service redis-server start
```

---

### 第二步：数据库初始化

#### 2.1 创建数据库

```sql
-- 连接到 MySQL
mysql -u root -p

-- 创建数据库
CREATE DATABASE IF NOT EXISTS teamdining 
    CHARACTER SET utf8mb4 
    COLLATE utf8mb4_unicode_ci;

-- 验证
SHOW DATABASES;
USE teamdining;
```

#### 2.2 配置数据库连接

编辑 `src/main/resources/application.properties`：

```properties
# 根据你的实际配置修改
spring.datasource.url=jdbc:mysql://localhost:3306/teamdining?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai
spring.datasource.username=root
spring.datasource.password=你的MySQL密码
```

> **注意**：如果 MySQL 密码不是 `root`，请修改 `application.properties` 中的 `spring.datasource.password` 值。

#### 2.3 数据库表自动创建

项目使用 JPA 的 `ddl-auto=update`，首次启动时会自动创建表结构，无需手动执行 SQL。

---

### 第三步：Redis 配置

#### 3.1 启动 Redis

确保 Redis 服务正在运行：

```bash
# Windows 版本
redis-server.exe

# 或使用 Docker
docker start redis

# 验证连接
redis-cli ping
```

#### 3.2 配置 Redis（如需要）

如果 Redis 设置了密码，编辑 `application.properties`：

```properties
spring.data.redis.password=你的Redis密码
```

默认配置（无密码）即可用于本地开发。

---

### 第四步：编译和运行项目

#### 4.1 使用 Maven 编译

在项目根目录执行：

```bash
# 清理并编译
mvn clean compile

# 或打包（生成 jar 文件）
mvn clean package
```

#### 4.2 运行项目

**方式1：使用 Maven 运行（推荐）**

```bash
mvn spring-boot:run
```

**方式2：使用 IDE 运行**

1. 打开 IntelliJ IDEA / Eclipse
2. 导入项目（Import Maven Project）
3. 找到 `Application.java`（`src/main/java/com/example/teamdining/Application.java`）
4. 右键 -> Run 'Application.main()'

**方式3：运行打包后的 jar**

```bash
# 先打包
mvn clean package

# 运行 jar
java -jar target/team-dining-0.0.1-SNAPSHOT.jar
```

#### 4.3 验证服务启动

启动成功后，你应该看到类似输出：

```
Started Application in X.XXX seconds
```

访问健康检查端点：

```
http://localhost:8080/actuator/health
```

或测试 API：

```
http://localhost:8080/api/team
```

---

### 第五步：配置验证

#### 5.1 检查服务状态

1. **后端服务**：http://localhost:8080
2. **健康检查**：http://localhost:8080/actuator/health
3. **API 测试**：
   - 创建团队：`POST http://localhost:8080/api/team`
   - 获取商户列表：`GET http://localhost:8080/api/merchants`

#### 5.2 检查数据库

```sql
-- 查看创建的表
USE teamdining;
SHOW TABLES;

-- 应该看到以下表：
-- team
-- team_member
-- merchant
-- user_feature
-- user_visit_record
```

#### 5.3 检查 Redis

```bash
redis-cli
> keys *
> # 应该能看到一些缓存键（如果已有数据）
```

---

## 🔧 常见问题排查

### 问题1：Java 版本不匹配

**错误信息**：
```
Unsupported class file major version XX
```

**解决方案**：
- 确保使用 Java 17 或更高版本
- 检查 `JAVA_HOME` 环境变量
- 在 IDE 中设置项目 JDK 为 17

### 问题2：MySQL 连接失败

**错误信息**：
```
Communications link failure
Access denied for user 'root'@'localhost'
```

**解决方案**：
1. 检查 MySQL 服务是否启动
2. 验证用户名和密码是否正确
3. 检查 `application.properties` 中的数据库配置
4. 确认数据库 `teamdining` 已创建

### 问题3：Redis 连接失败

**错误信息**：
```
Unable to connect to Redis
Connection refused
```

**解决方案**：
1. 检查 Redis 服务是否启动
2. 验证端口 6379 是否被占用
3. 检查防火墙设置
4. 如果使用 Docker，确认容器正在运行：`docker ps`

### 问题4：端口被占用

**错误信息**：
```
Port 8080 is already in use
```

**解决方案**：
1. 修改 `application.properties` 中的端口：
   ```properties
   server.port=8081
   ```
2. 或关闭占用 8080 端口的程序：
   ```bash
   # Windows
   netstat -ano | findstr :8080
   taskkill /PID <进程ID> /F
   ```

### 问题5：Maven 依赖下载失败

**错误信息**：
```
Could not resolve dependencies
```

**解决方案**：
1. 检查网络连接
2. 配置 Maven 镜像（编辑 `~/.m2/settings.xml`）：
   ```xml
   <mirrors>
     <mirror>
       <id>aliyun</id>
       <mirrorOf>central</mirrorOf>
       <url>https://maven.aliyun.com/repository/public</url>
     </mirror>
   </mirrors>
   ```
3. 清理并重新下载：
   ```bash
   mvn clean install -U
   ```

---

## 📝 配置文件说明

### application.properties 关键配置

```properties
# 数据源类型：memory（内存）或 database（数据库）
app.datasource.type=database

# 服务器端口
server.port=8080

# MySQL 配置
spring.datasource.url=jdbc:mysql://localhost:3306/teamdining?...
spring.datasource.username=root
spring.datasource.password=root

# JPA 配置（自动创建表）
spring.jpa.hibernate.ddl-auto=update

# Redis 配置
spring.data.redis.host=localhost
spring.data.redis.port=6379

# 爬虫配置
app.crawler.merchant.enabled=true
app.crawler.merchant.schedule-cron=0 0 2 * * ?  # 每天凌晨2点执行
```

---

## 🎯 快速启动脚本

### Windows 批处理脚本

创建 `start.bat`：

```batch
@echo off
echo Starting Team Dining Service...

REM 检查 Java
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo Error: Java is not installed or not in PATH
    pause
    exit /b 1
)

REM 检查 MySQL（可选）
net start MySQL80 >nul 2>&1

REM 启动 Redis（如果使用 Windows 版本）
start /B redis-server.exe

REM 启动 Spring Boot
echo Starting Spring Boot application...
mvn spring-boot:run

pause
```

### 使用脚本

```bash
# 双击 start.bat 或在命令行执行
start.bat
```

---

## 📊 服务监控

### Actuator 端点

Spring Boot Actuator 提供了监控端点：

- **健康检查**：http://localhost:8080/actuator/health
- **应用信息**：http://localhost:8080/actuator/info
- **所有端点**：http://localhost:8080/actuator

### 日志查看

日志输出在控制台，也可以配置输出到文件：

```properties
# 在 application.properties 中添加
logging.file.name=logs/team-dining.log
logging.file.max-size=10MB
logging.file.max-history=30
```

---

## 🔄 开发模式 vs 生产模式

### 开发模式（当前配置）

- 使用 `ddl-auto=update` 自动创建/更新表
- 显示 SQL 日志：`spring.jpa.show-sql=true`
- 使用内存数据源或本地数据库
- 日志级别：INFO/DEBUG

### 生产模式建议

1. 修改 `ddl-auto=validate` 或 `none`（不自动修改表结构）
2. 关闭 SQL 日志
3. 使用强密码
4. 配置 HTTPS
5. 设置日志级别为 WARN/ERROR
6. 配置连接池参数
7. 启用 Redis 密码认证

---

## 📚 下一步

1. **测试 API**：使用 Postman 或 curl 测试各个接口
2. **查看文档**：阅读 `docs/` 目录下的其他文档
3. **前端集成**：如果前端项目已准备好，可以启动前端服务
4. **数据初始化**：可以手动添加一些测试数据

---

## 🆘 获取帮助

如果遇到问题：

1. 查看日志输出，寻找错误信息
2. 检查本文档的"常见问题排查"部分
3. 查看项目文档：`docs/` 目录
4. 检查 GitHub Issues（如果有）

---

**祝部署顺利！** 🎉

