#!/bin/bash

echo "========================================"
echo "  团餐推荐系统 - 服务启动脚本 (v8)"
echo "========================================"
echo ""

# 检查 Java 和 JDK
echo "[1/5] 检查 Java 环境..."
if ! command -v java &> /dev/null; then
    echo "[错误] Java 未安装或未添加到 PATH"
    echo "请先安装 Java 17 并配置环境变量"
    exit 1
fi

# 检查是否是JDK（不是JRE）
if ! command -v javac &> /dev/null; then
    echo "[错误] 检测到 JRE 而不是 JDK"
    echo "Maven 编译需要 JDK，请安装 JDK 17 并设置 JAVA_HOME"
    echo ""
    if [ -z "$JAVA_HOME" ]; then
        echo "[错误] JAVA_HOME 未设置"
        echo "请设置 JAVA_HOME 指向 JDK 安装目录，例如："
        echo "  export JAVA_HOME=/usr/lib/jvm/java-17-openjdk"
    else
        echo "JAVA_HOME=$JAVA_HOME"
        echo "[提示] 请确认 JAVA_HOME 指向 JDK 而不是 JRE"
    fi
    exit 1
fi

# 检查 JAVA_HOME
if [ -z "$JAVA_HOME" ]; then
    echo "[警告] JAVA_HOME 未设置，Maven 可能无法正确编译"
    echo "[提示] 建议设置 JAVA_HOME 环境变量指向 JDK 安装目录"
else
    echo "[成功] JAVA_HOME=$JAVA_HOME"
fi

echo "[成功] Java 环境检查通过（JDK）"
echo ""

# 检查 Maven
echo "[2/5] 检查 Maven 环境..."
if ! command -v mvn &> /dev/null; then
    echo "[错误] Maven 未安装或未添加到 PATH"
    echo "请先安装 Maven 并配置环境变量"
    exit 1
fi
echo "[成功] Maven 环境检查通过"
echo ""

# 检查 MySQL（可选）
echo "[3/5] 检查 MySQL 服务..."
if command -v mysql &> /dev/null; then
    if mysqladmin ping -h localhost -u root -p 2>/dev/null | grep -q "alive"; then
        echo "[成功] MySQL 服务正在运行"
    else
        echo "[警告] MySQL 服务未运行或无法连接"
    fi
else
    echo "[警告] 未检测到 MySQL 客户端"
fi
echo ""

# 检查 Redis（可选）
echo "[4/5] 检查 Redis 服务..."
if command -v redis-cli &> /dev/null; then
    if redis-cli ping &> /dev/null; then
        echo "[成功] Redis 服务正在运行"
    else
        echo "[警告] Redis 未运行"
        echo "[提示] 启动 Redis: sudo service redis-server start"
        echo "[提示] 或使用 Docker: docker start redis"
    fi
else
    echo "[警告] 未检测到 Redis 客户端"
fi
echo ""

# 检查环境变量（可选）
echo "[5/5] 检查环境变量配置..."
if [ -z "$APP_GEOCODING_AMAP_KEY" ] && [ -z "$APP_CRAWLER_MEITUAN_USER_COOKIE" ]; then
    echo "[提示] 未检测到环境变量配置"
    echo "[提示] 如需使用地理编码或用户订单爬取功能，请配置："
    echo "       export APP_GEOCODING_AMAP_KEY=your_key"
    echo "       export APP_CRAWLER_MEITUAN_USER_COOKIE=your_cookie"
    echo "[提示] 或在 application.properties 中直接配置（不推荐用于生产环境）"
else
    echo "[成功] 检测到环境变量配置"
fi
echo ""

echo "========================================"
echo "  开始启动 Spring Boot 应用..."
echo "========================================"
echo ""
echo "服务将在以下地址启动："
echo "  - 后端 API: http://localhost:8080"
echo "  - 健康检查: http://localhost:8080/actuator/health"
echo "  - 监控指标: http://localhost:8080/actuator/metrics"
echo ""
echo "v8新功能："
echo "  - 监控指标：集成 Micrometer"
echo "  - 告警机制：支持 Webhook 和邮件通知"
echo "  - 重试机制：自动重试失败请求"
echo "  - 合规检查：Robots.txt 检查"
echo ""
echo "按 Ctrl+C 停止服务"
echo ""

# 启动 Spring Boot
mvn spring-boot:run

