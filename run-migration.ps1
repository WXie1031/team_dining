# 执行数据库迁移脚本
# 使用方法：.\run-migration.ps1

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "执行数据库迁移脚本" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# 数据库配置（从 application.properties 读取）
$dbName = "teamdining"
$dbUser = "root"
$dbPassword = "001031"
$dbHost = "localhost"
$dbPort = "3306"

# SQL 文件路径
$sqlFile = "docs\database_migration_team_status.sql"

# 检查 SQL 文件是否存在
if (-not (Test-Path $sqlFile)) {
    Write-Host "❌ 错误：找不到 SQL 文件: $sqlFile" -ForegroundColor Red
    exit 1
}

Write-Host "📄 SQL 文件: $sqlFile" -ForegroundColor Green
Write-Host "📊 数据库: $dbName" -ForegroundColor Green
Write-Host "👤 用户: $dbUser" -ForegroundColor Green
Write-Host ""

# 尝试查找 MySQL 命令
$mysqlPath = $null

# 常见 MySQL 安装路径
$possiblePaths = @(
    "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe",
    "C:\Program Files\MySQL\MySQL Server 8.1\bin\mysql.exe",
    "C:\Program Files\MySQL\MySQL Server 5.7\bin\mysql.exe",
    "mysql.exe"
)

$mysqlExe = $null
foreach ($path in $possiblePaths) {
    if (Test-Path $path) {
        $mysqlExe = $path
        break
    }
    # 尝试在 PATH 中查找
    $found = Get-Command $path -ErrorAction SilentlyContinue
    if ($found) {
        $mysqlExe = $found.Source
        break
    }
}

if (-not $mysqlExe) {
    Write-Host "❌ 错误：找不到 MySQL 客户端！" -ForegroundColor Red
    Write-Host ""
    Write-Host "请选择以下方式之一：" -ForegroundColor Yellow
    Write-Host "1. 将 MySQL bin 目录添加到 PATH 环境变量" -ForegroundColor Yellow
    Write-Host "2. 修改此脚本，设置 mysqlExe 变量为 MySQL 的完整路径" -ForegroundColor Yellow
    Write-Host "3. 使用 MySQL Workbench 或其他工具手动执行 SQL 文件" -ForegroundColor Yellow
    Write-Host ""
    Write-Host "SQL 文件位置: $((Get-Item $sqlFile).FullName)" -ForegroundColor Cyan
    exit 1
}

Write-Host "✅ 找到 MySQL: $mysqlExe" -ForegroundColor Green
Write-Host ""

# 构建 MySQL 连接字符串
$connectionString = "-h$dbHost -P$dbPort -u$dbUser -p$dbPassword"

Write-Host "🚀 开始执行迁移..." -ForegroundColor Cyan
Write-Host ""

try {
    # 读取 SQL 文件内容（使用 UTF-8 编码）
    $sqlContent = Get-Content $sqlFile -Encoding UTF8 -Raw
    
    # 执行 SQL
    $sqlContent | & $mysqlExe $connectionString $dbName
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host ""
        Write-Host "✅ 迁移执行成功！" -ForegroundColor Green
        Write-Host ""
        Write-Host "验证步骤：" -ForegroundColor Cyan
        Write-Host "1. 检查 team 表的 status 字段" -ForegroundColor Yellow
        Write-Host "2. 检查 team_application 表是否创建" -ForegroundColor Yellow
        Write-Host ""
        Write-Host "执行以下命令验证：" -ForegroundColor Cyan
        Write-Host "  mysql -u $dbUser -p$dbPassword $dbName -e `"SHOW COLUMNS FROM team LIKE 'status'; SHOW TABLES LIKE 'team_application';`"" -ForegroundColor Gray
    } else {
        Write-Host ""
        Write-Host "❌ 迁移执行失败！退出代码: $LASTEXITCODE" -ForegroundColor Red
        Write-Host ""
        Write-Host "请检查：" -ForegroundColor Yellow
        Write-Host "1. 数据库连接信息是否正确" -ForegroundColor Yellow
        Write-Host "2. 数据库 teamdining 是否存在" -ForegroundColor Yellow
        Write-Host "3. 是否有足够的权限执行 ALTER TABLE 和 CREATE TABLE" -ForegroundColor Yellow
        exit 1
    }
} catch {
    Write-Host ""
    Write-Host "❌ 执行出错: $_" -ForegroundColor Red
    exit 1
}

Write-Host ""
Write-Host "按任意键退出..." -ForegroundColor Gray
$null = $Host.UI.RawUI.ReadKey("NoEcho,IncludeKeyDown")

