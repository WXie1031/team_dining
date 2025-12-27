# 健康检查脚本
$url = "http://localhost:8080/actuator/health"
$maxAttempts = 30
$delay = 2

Write-Host "等待服务启动..." -ForegroundColor Yellow

for ($i = 1; $i -le $maxAttempts; $i++) {
    try {
        $response = Invoke-WebRequest -Uri $url -TimeoutSec 2 -ErrorAction Stop
        if ($response.StatusCode -eq 200) {
            Write-Host "[成功] 服务已启动！" -ForegroundColor Green
            Write-Host $response.Content
            exit 0
        }
    } catch {
        Write-Host "[$i/$maxAttempts] 等待服务启动..." -ForegroundColor Gray
        Start-Sleep -Seconds $delay
    }
}

Write-Host "[错误] 服务启动超时或健康检查失败" -ForegroundColor Red
Write-Host "请检查："
Write-Host "  1. 服务是否正常启动"
Write-Host "  2. 端口 8080 是否被占用"
Write-Host "  3. 数据库连接是否正常"
exit 1

