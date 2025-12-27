@echo off
chcp 65001 >nul

REM 如果JAVA_HOME已设置，优先使用它（确保Maven使用正确的JDK）
if not "%JAVA_HOME%"=="" (
    set "PATH=%JAVA_HOME%\bin;%PATH%"
)

echo ========================================
echo   团餐推荐系统 - 服务启动脚本 (v8)
echo ========================================
echo.

REM 检查 Java 和 JDK
echo [1/5] 检查 Java 环境...
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo [错误] Java 未安装或未添加到 PATH
    echo 请先安装 Java 17 并配置环境变量
    pause
    exit /b 1
)

REM 检查是否是JDK（不是JRE）
javac -version >nul 2>&1
if %errorlevel% neq 0 (
    echo [错误] 检测到 JRE 而不是 JDK
    echo Maven 编译需要 JDK，请安装 JDK 17 并设置 JAVA_HOME
    echo.
    echo 检查 JAVA_HOME 环境变量：
    if "%JAVA_HOME%"=="" (
        echo [错误] JAVA_HOME 未设置
        echo 请设置 JAVA_HOME 指向 JDK 安装目录，例如：
        echo   set JAVA_HOME=C:\Program Files\Java\jdk-17
    ) else (
        echo JAVA_HOME=%JAVA_HOME%
        echo [提示] 请确认 JAVA_HOME 指向 JDK 而不是 JRE
    )
    pause
    exit /b 1
)

REM 检查 JAVA_HOME
if "%JAVA_HOME%"=="" (
    echo [警告] JAVA_HOME 未设置，Maven 可能无法正确编译
    echo [提示] 建议设置 JAVA_HOME 环境变量指向 JDK 安装目录
) else (
    echo [成功] JAVA_HOME=%JAVA_HOME%
)

echo [成功] Java 环境检查通过（JDK）
echo.

REM 检查 Maven
echo [2/5] 检查 Maven 环境...
mvn -version >nul 2>&1
if %errorlevel% neq 0 (
    echo [错误] Maven 未安装或未添加到 PATH
    echo 请先安装 Maven 并配置环境变量
    pause
    exit /b 1
)

REM 检查Maven使用的Java版本（快速检查）
echo 检查 Maven 使用的 Java 版本...
mvn -version 2>&1 | findstr /i /c:"Java version" | findstr /i /c:"1.8" >nul 2>&1
if %errorlevel% equ 0 (
    echo [错误] Maven 正在使用 Java 1.8，但项目需要 Java 17
    echo.
    echo 解决方案：
    echo 1. 确认 JAVA_HOME 指向 JDK 17
    echo    当前 JAVA_HOME: %JAVA_HOME%
    echo.
    echo 2. 运行修复脚本（推荐）：
    echo    .\fix-maven-java.bat
    echo.
    echo 3. 或手动设置并重启命令行：
    echo    set JAVA_HOME=d:\Program Files\Java\jdk-17
    echo    set PATH=%%JAVA_HOME%%\bin;%%PATH%%
    echo.
    pause
    exit /b 1
)

REM 如果JAVA_HOME已设置，显示提示信息
if not "%JAVA_HOME%"=="" (
    echo [提示] JAVA_HOME=%JAVA_HOME%
    echo [提示] Maven 应该使用此 JDK
)

echo [成功] Maven 环境检查通过
echo.

REM 检查 MySQL（可选）
echo [3/5] 检查 MySQL 服务...
sc query MySQL80 >nul 2>&1
if %errorlevel% equ 0 (
    sc query MySQL80 | find "RUNNING" >nul
    if %errorlevel% neq 0 (
        echo [警告] MySQL 服务未运行，尝试启动...
        net start MySQL80 >nul 2>&1
        if %errorlevel% equ 0 (
            echo [成功] MySQL 服务已启动
        ) else (
            echo [警告] 无法自动启动 MySQL，请手动启动
        )
    ) else (
        echo [成功] MySQL 服务正在运行
    )
) else (
    echo [警告] 未检测到 MySQL 服务，请确保 MySQL 已安装并运行
)
echo.

REM 检查 Redis（可选）
echo [4/5] 检查 Redis 服务...
redis-cli ping >nul 2>&1
if %errorlevel% neq 0 (
    echo [警告] Redis 未运行或未安装
    echo [提示] 如果使用 Docker，请运行: docker start redis
    echo [提示] 如果使用 Windows 版本，请先启动 redis-server.exe
) else (
    echo [成功] Redis 服务正在运行
)
echo.

REM 检查环境变量（可选）
echo [5/5] 检查环境变量配置...
if "%APP_GEOCODING_AMAP_KEY%"=="" (
    if "%APP_CRAWLER_MEITUAN_USER_COOKIE%"=="" (
        echo [提示] 未检测到环境变量配置
        echo [提示] 如需使用地理编码或用户订单爬取功能，请配置：
        echo        set APP_GEOCODING_AMAP_KEY=your_key
        echo        set APP_CRAWLER_MEITUAN_USER_COOKIE=your_cookie
        echo [提示] 或在 application.properties 中直接配置（不推荐用于生产环境）
    ) else (
        echo [成功] 检测到环境变量配置
    )
) else (
    echo [成功] 检测到环境变量配置
)
echo.

echo ========================================
echo   开始启动 Spring Boot 应用...
echo ========================================
echo.
echo 服务将在以下地址启动：
echo   - 后端 API: http://localhost:8080
echo   - 健康检查: http://localhost:8080/actuator/health
echo   - 监控指标: http://localhost:8080/actuator/metrics
echo.
echo v8新功能：
echo   - 监控指标：集成 Micrometer
echo   - 告警机制：支持 Webhook 和邮件通知
echo   - 重试机制：自动重试失败请求
echo   - 合规检查：Robots.txt 检查
echo.
echo 按 Ctrl+C 停止服务
echo.

REM 启动 Spring Boot
echo 正在启动服务，请稍候...
echo.

REM 确保使用正确的JAVA_HOME（再次设置，以防万一）
if not "%JAVA_HOME%"=="" (
    set "PATH=%JAVA_HOME%\bin;%PATH%"
    echo [提示] 使用 JAVA_HOME: %JAVA_HOME%
)

REM 启动Spring Boot
mvn spring-boot:run

REM 如果启动失败，提示用户
if %errorlevel% neq 0 (
    echo.
    echo [错误] 服务启动失败
    echo.
    echo 常见问题排查：
    echo 1. 确认已安装 JDK 17（不是 JRE）
    echo 2. 确认 JAVA_HOME 环境变量指向 JDK
    echo 3. 确认 MySQL 服务正在运行
    echo 4. 确认 Redis 服务正在运行（可选）
    echo 5. 检查 application.properties 中的数据库配置
    echo.
    pause
    exit /b 1
)

pause

