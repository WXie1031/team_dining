# PowerShell 执行 SQL 文件 - 简单方法

## 问题
PowerShell 执行 SQL 文件时，中文注释可能出现乱码导致语法错误。

## 解决方案

### 方法1：指定 UTF-8 编码（推荐）

```powershell
# 使用 -Encoding UTF8 参数
Get-Content docs\database_schema.sql -Encoding UTF8 | mysql -u root -p
```

### 方法2：使用初始化脚本

```powershell
.\init-database.ps1
```

### 方法3：设置控制台编码后执行

```powershell
# 设置控制台编码为UTF-8
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
chcp 65001

# 执行SQL文件
Get-Content docs\database_schema.sql | mysql -u root -p
```

### 方法4：在 MySQL 客户端中执行（最稳定）

```powershell
# 1. 连接到MySQL
mysql -u root -p

# 2. 在MySQL命令行中执行（使用正斜杠）
source docs/database_schema.sql
```

## 快速命令（复制即用）

```powershell
Get-Content docs\database_schema.sql -Encoding UTF8 | mysql -u root -p
```

