#!/bin/bash

# ============================================
# 团餐推荐系统 - 数据库初始化脚本 (Bash)
# ============================================

DATABASE_NAME="${DATABASE_NAME:-teamdining}"
USERNAME="${MYSQL_USER:-root}"
PASSWORD="${MYSQL_PASSWORD:-}"
HOST="${MYSQL_HOST:-localhost}"
PORT="${MYSQL_PORT:-3306}"
SQL_FILE="${SQL_FILE:-docs/database_schema.sql}"

echo "========================================"
echo "  数据库初始化脚本"
echo "========================================"
echo ""

# 检查MySQL是否可用
echo "[1/4] 检查MySQL环境..."
if ! command -v mysql &> /dev/null; then
    echo "[错误] MySQL客户端未安装或未添加到PATH"
    echo "请先安装MySQL客户端并配置环境变量"
    exit 1
fi
echo "[成功] MySQL客户端可用"
echo ""

# 检查SQL文件是否存在
echo "[2/4] 检查SQL文件..."
if [ ! -f "$SQL_FILE" ]; then
    echo "[错误] SQL文件不存在: $SQL_FILE"
    echo "请确认文件路径是否正确"
    exit 1
fi
echo "[成功] SQL文件存在: $SQL_FILE"
echo ""

# 提示输入密码（如果未提供）
if [ -z "$PASSWORD" ]; then
    echo "[3/4] 输入MySQL密码..."
    read -sp "请输入MySQL root密码: " PASSWORD
    echo ""
else
    echo "[3/4] 使用环境变量中的密码..."
fi
echo ""

# 执行SQL文件
echo "[4/4] 执行SQL文件..."
echo "数据库: $DATABASE_NAME"
echo "主机: $HOST:$PORT"
echo "用户: $USERNAME"
echo ""

# 执行SQL文件
if mysql -h "$HOST" -P "$PORT" -u "$USERNAME" -p"$PASSWORD" < "$SQL_FILE" 2>&1; then
    echo ""
    echo "[成功] 数据库初始化完成！"
    echo ""
    echo "已创建以下表："
    echo "  - user_feature (用户特征表)"
    echo "  - user_visit_record (用户访问记录表)"
    echo "  - merchant (商户表)"
    echo "  - team (团队表)"
    echo "  - team_member (团队成员表)"
    echo ""
    echo "验证数据库："
    echo "  mysql -u $USERNAME -p -e 'USE $DATABASE_NAME; SHOW TABLES;'"
else
    echo ""
    echo "[错误] 数据库初始化失败，请检查错误信息"
    exit 1
fi

echo ""

