#!/bin/bash

echo "========================================"
echo "启动前端开发服务器"
echo "========================================"
echo ""

cd frontend || exit 1

if [ ! -d "node_modules" ]; then
    echo "[1/2] 安装依赖..."
    npm install --registry=https://registry.npmmirror.com
    if [ $? -ne 0 ]; then
        echo "❌ 依赖安装失败！"
        exit 1
    fi
    echo "✅ 依赖安装完成"
    echo ""
else
    echo "✅ 依赖已存在，跳过安装"
    echo ""
fi

echo "[2/2] 启动开发服务器..."
echo ""
echo "📝 前端地址: http://localhost:5173"
echo "📝 后端地址: http://localhost:8080"
echo ""
echo "💡 提示：确保后端服务已启动！"
echo ""

npm run dev

