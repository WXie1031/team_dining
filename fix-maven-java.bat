@echo off
chcp 65001 >nul
echo ========================================
echo   Maven Java版本修复脚本
echo ========================================
echo.

REM 检查当前Java版本
echo [1/3] 检查当前Java环境...
java -version 2>&1 | findstr /i "version"
echo.

REM 检查Maven使用的Java版本
echo [2/3] 检查Maven使用的Java版本...
mvn -version 2>&1 | findstr /i "Java version"
echo.

REM 检查JAVA_HOME
echo [3/3] 检查JAVA_HOME...
if "%JAVA_HOME%"=="" (
    echo [错误] JAVA_HOME未设置
    echo 请先设置JAVA_HOME，例如：
    echo   set JAVA_HOME=d:\Program Files\Java\jdk-17
    pause
    exit /b 1
) else (
    echo [成功] JAVA_HOME=%JAVA_HOME%
    
    REM 检查JAVA_HOME是否指向JDK 17
    "%JAVA_HOME%\bin\java.exe" -version 2>&1 | findstr /i "version"
    echo.
    
    REM 设置PATH，确保Maven使用JAVA_HOME
    set "PATH=%JAVA_HOME%\bin;%PATH%"
    echo [成功] 已设置PATH，Maven将使用JAVA_HOME中的JDK
    echo.
)

echo 验证Maven现在使用的Java版本...
mvn -version 2>&1 | findstr /i "Java version"

REM 检查是否是Java 17
mvn -version 2>&1 | findstr /i "Java version" | findstr /i "17" >nul
if %errorlevel% equ 0 (
    echo [成功] Maven已配置为使用Java 17
) else (
    echo [警告] Maven仍在使用其他Java版本
    echo.
    echo 建议：
    echo   1. 确认JAVA_HOME指向JDK 17
    echo   2. 重启命令行窗口
    echo   3. 或手动设置: set JAVA_HOME=d:\Program Files\Java\jdk-17
)

echo.
echo 现在可以运行: .\start.bat
echo.
pause

