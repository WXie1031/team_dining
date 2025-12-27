@echo off
chcp 65001 >nul
echo ========================================
echo 启动前端开发服务器
echo ========================================
echo.

REM 检查 Node.js 是否安装
where node >nul 2>&1
if %errorlevel% neq 0 (
    echo ❌ 错误：未检测到 Node.js！
    echo.
    echo 📝 请先安装 Node.js：
    echo    1. 访问 https://nodejs.org/ 下载安装包
    echo    2. 或使用 winget 安装：winget install OpenJS.NodeJS
    echo    3. 安装完成后重新运行此脚本
    echo.
    pause
    exit /b 1
)

REM 检查 npm 是否可用
where npm >nul 2>&1
if %errorlevel% neq 0 (
    echo ❌ 错误：未检测到 npm！
    echo.
    echo 📝 npm 应该随 Node.js 一起安装，请检查 Node.js 安装是否完整
    echo.
    pause
    exit /b 1
)

REM 显示 Node.js 和 npm 版本
echo ✅ 环境检查通过
echo    Node.js 版本:
node -v
echo    npm 版本:
npm -v
echo.

cd frontend

if not exist node_modules (
    echo [1/2] 安装依赖...
    call npm install --registry=https://registry.npmmirror.com
    if errorlevel 1 (
        echo ❌ 依赖安装失败！
        pause
        exit /b 1
    )
    echo ✅ 依赖安装完成
    echo.
) else (
    echo ✅ 依赖已存在，跳过安装
    echo.
)

echo [2/2] 启动开发服务器...
echo.
echo 📝 前端地址: http://localhost:5173
echo 📝 后端地址: http://localhost:8080
echo.
echo 💡 提示：确保后端服务已启动！
echo.

call npm run dev

pause

