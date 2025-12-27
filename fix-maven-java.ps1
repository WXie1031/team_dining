# 修复Maven使用错误Java版本的问题

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  Maven Java版本修复脚本" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# 检查当前Java版本
Write-Host "[1/3] 检查当前Java环境..." -ForegroundColor Yellow
$javaVersion = java -version 2>&1 | Select-String "version"
Write-Host "当前Java: $javaVersion" -ForegroundColor Gray

# 检查Maven使用的Java版本
Write-Host "[2/3] 检查Maven使用的Java版本..." -ForegroundColor Yellow
$mavenJava = mvn -version 2>&1 | Select-String "Java version"
Write-Host "Maven使用: $mavenJava" -ForegroundColor Gray

# 检查JAVA_HOME
Write-Host "[3/3] 检查JAVA_HOME..." -ForegroundColor Yellow
if ($env:JAVA_HOME) {
    Write-Host "JAVA_HOME: $env:JAVA_HOME" -ForegroundColor Green
    
    # 检查JAVA_HOME是否指向JDK 17
    $jdkVersion = & "$env:JAVA_HOME\bin\java.exe" -version 2>&1 | Select-String "version"
    Write-Host "JAVA_HOME中的Java: $jdkVersion" -ForegroundColor Gray
    
    # 设置PATH，确保Maven使用JAVA_HOME
    $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
    Write-Host "[成功] 已设置PATH，Maven将使用JAVA_HOME中的JDK" -ForegroundColor Green
} else {
    Write-Host "[错误] JAVA_HOME未设置" -ForegroundColor Red
    Write-Host "请先设置JAVA_HOME，例如：" -ForegroundColor Yellow
    Write-Host '  $env:JAVA_HOME = "d:\Program Files\Java\jdk-17"' -ForegroundColor Cyan
    exit 1
}

Write-Host ""
Write-Host "验证Maven现在使用的Java版本..." -ForegroundColor Yellow
$newMavenJava = mvn -version 2>&1 | Select-String "Java version"
Write-Host "Maven现在使用: $newMavenJava" -ForegroundColor Gray

# 检查是否是Java 17
if ($newMavenJava -match "17") {
    Write-Host "[成功] Maven已配置为使用Java 17" -ForegroundColor Green
} else {
    Write-Host "[警告] Maven仍在使用其他Java版本" -ForegroundColor Yellow
    Write-Host "建议：" -ForegroundColor Yellow
    Write-Host "  1. 确认JAVA_HOME指向JDK 17" -ForegroundColor Cyan
    Write-Host "  2. 重启命令行窗口" -ForegroundColor Cyan
    Write-Host "  3. 或运行: .\fix-maven-java.ps1" -ForegroundColor Cyan
}

Write-Host ""
Write-Host "现在可以运行: .\start.bat" -ForegroundColor Green

