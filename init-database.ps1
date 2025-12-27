# ============================================
# 团餐推荐系统 - 数据库初始化脚本 (PowerShell)
# ============================================

param(
    [string]$DatabaseName = "teamdining",
    [string]$Username = "root",
    [string]$Password = "",
    [string]$Host = "localhost",
    [string]$Port = "3306",
    [string]$SqlFile = "docs\database_schema.sql"
)

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  数据库初始化脚本" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# 检查MySQL是否可用
Write-Host "[1/4] 检查MySQL环境..." -ForegroundColor Yellow
try {
    $mysqlVersion = mysql --version 2>&1
    if ($LASTEXITCODE -eq 0) {
        Write-Host "[成功] MySQL客户端可用: $mysqlVersion" -ForegroundColor Green
    } else {
        Write-Host "[错误] MySQL客户端未安装或未添加到PATH" -ForegroundColor Red
        Write-Host "请先安装MySQL客户端并配置环境变量" -ForegroundColor Red
        exit 1
    }
} catch {
    Write-Host "[错误] MySQL客户端未安装或未添加到PATH" -ForegroundColor Red
    Write-Host "请先安装MySQL客户端并配置环境变量" -ForegroundColor Red
    exit 1
}
Write-Host ""

# 检查SQL文件是否存在
Write-Host "[2/4] 检查SQL文件..." -ForegroundColor Yellow
if (-not (Test-Path $SqlFile)) {
    Write-Host "[错误] SQL文件不存在: $SqlFile" -ForegroundColor Red
    Write-Host "请确认文件路径是否正确" -ForegroundColor Red
    exit 1
}
Write-Host "[成功] SQL文件存在: $SqlFile" -ForegroundColor Green
Write-Host ""

# 提示输入密码（如果未提供）
if ([string]::IsNullOrEmpty($Password)) {
    Write-Host "[3/4] 输入MySQL密码..." -ForegroundColor Yellow
    $securePassword = Read-Host "请输入MySQL root密码" -AsSecureString
    $Password = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
        [Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePassword)
    )
} else {
    Write-Host "[3/4] 使用提供的密码..." -ForegroundColor Yellow
}
Write-Host ""

# 执行SQL文件
Write-Host "[4/4] 执行SQL文件..." -ForegroundColor Yellow
Write-Host "数据库: $DatabaseName" -ForegroundColor Cyan
Write-Host "主机: $Host:$Port" -ForegroundColor Cyan
Write-Host "用户: $Username" -ForegroundColor Cyan
Write-Host ""

# 构建MySQL命令
$mysqlCommand = "mysql -h $Host -P $Port -u $Username -p$Password"

# 执行SQL文件
try {
    # 使用UTF-8编码读取SQL文件，避免中文注释乱码
    $content = Get-Content $SqlFile -Raw -Encoding UTF8
    $content | & mysql -h $Host -P $Port -u $Username -p$Password --default-character-set=utf8mb4 2>&1
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host ""
        Write-Host "[成功] 数据库初始化完成！" -ForegroundColor Green
        Write-Host ""
        Write-Host "已创建以下表：" -ForegroundColor Cyan
        Write-Host "  - user_feature (用户特征表)" -ForegroundColor White
        Write-Host "  - user_visit_record (用户访问记录表)" -ForegroundColor White
        Write-Host "  - merchant (商户表)" -ForegroundColor White
        Write-Host "  - team (团队表)" -ForegroundColor White
        Write-Host "  - team_member (团队成员表)" -ForegroundColor White
        Write-Host ""
        Write-Host "验证数据库：" -ForegroundColor Cyan
        Write-Host "  mysql -u $Username -p$Password -e 'USE $DatabaseName; SHOW TABLES;'" -ForegroundColor Gray
    } else {
        Write-Host ""
        Write-Host "[错误] 数据库初始化失败，请检查错误信息" -ForegroundColor Red
        exit 1
    }
} catch {
    Write-Host ""
    Write-Host "[错误] 执行SQL文件时出错: $_" -ForegroundColor Red
    exit 1
}

Write-Host ""

