# 前端部署指南

本文档说明如何部署和运行项目的前端部分。

## 📋 目录

- [前置要求](#前置要求)
- [开发模式部署](#开发模式部署)
- [生产模式部署](#生产模式部署)
- [图片资源说明](#图片资源说明)
- [常见问题](#常见问题)

---

## 前置要求

### 1. 安装 Node.js 和 npm

确保已安装 Node.js 16+ 和 npm：

```bash
# 检查版本
node -v
npm -v
```

**Windows 安装**（推荐方式）：

**方式1：使用 winget（推荐，最简单）**
```powershell
# 以管理员身份运行 PowerShell
winget install OpenJS.NodeJS
```

**方式2：从官网下载**
1. 访问 [Node.js 官网](https://nodejs.org/)
2. 下载 LTS 版本（推荐 18.x 或 20.x）
3. 运行安装程序，**确保勾选 "Add to PATH"**
4. 安装完成后，**重新打开命令行窗口**

**方式3：使用 Chocolatey**
```powershell
# 需要先安装 Chocolatey
choco install nodejs
```

**验证安装**：
```powershell
# 重新打开 PowerShell 或 CMD
node -v    # 应显示：v18.x.x 或 v20.x.x
npm -v     # 应显示：9.x.x 或 10.x.x
```

**如果命令未找到**：
- 检查环境变量 PATH 是否包含 Node.js 安装路径（通常是 `C:\Program Files\nodejs\`）
- 重启命令行窗口或重启电脑
- 手动添加到 PATH：
  1. 右键"此电脑" → 属性 → 高级系统设置 → 环境变量
  2. 在"系统变量"中找到 `Path`，点击"编辑"
  3. 添加 Node.js 安装路径（如 `C:\Program Files\nodejs\`）

**Linux/Mac 安装**：
```bash
# 使用 nvm（推荐）
curl -o- https://raw.githubusercontent.com/nvm-sh/nvm/v0.39.0/install.sh | bash
nvm install 18
nvm use 18

# 或使用包管理器
# Ubuntu/Debian
sudo apt update
sudo apt install nodejs npm

# macOS (使用 Homebrew)
brew install node
```

### 2. 确保后端服务运行

前端需要连接到后端 API（默认 `http://localhost:8080`），请确保后端服务已启动。

---

## 开发模式部署

开发模式使用 Vite 开发服务器，支持热重载，适合开发和调试。

### 步骤

1. **进入前端目录**
   ```bash
   cd frontend
   ```

2. **安装依赖**
   ```bash
   npm install
   ```
   
   如果安装速度慢，可以使用国内镜像：
   ```bash
   npm install --registry=https://registry.npmmirror.com
   ```

3. **启动开发服务器**
   ```bash
   npm run dev
   ```

4. **访问前端**
   - 打开浏览器访问：`http://localhost:5173`
   - Vite 会自动代理 `/api` 请求到后端 `http://localhost:8080`

### 开发模式特点

- ✅ **热重载**：修改代码后自动刷新
- ✅ **快速启动**：无需构建，直接运行
- ✅ **代理配置**：自动处理跨域问题
- ✅ **开发工具**：支持 React DevTools

### 配置说明

开发模式配置在 `frontend/vite.config.js`：

```javascript
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,  // 前端端口
    proxy: {
      "/api": {
        target: "http://localhost:8080",  // 后端地址
        changeOrigin: true
      }
    }
  }
});
```

如果需要修改端口或后端地址，编辑此文件。

---

## 生产模式部署

生产模式将前端构建为静态文件，可以部署到 Spring Boot 的静态资源目录，实现前后端一体化部署。

### 方式1：部署到 Spring Boot（推荐）

#### 步骤

1. **构建前端**
   ```bash
   cd frontend
   npm install
   npm run build
   ```
   
   构建完成后，会在 `frontend/dist` 目录生成静态文件。

2. **复制到 Spring Boot 静态资源目录**
   
   **Windows:**
   ```powershell
   # 创建静态资源目录
   New-Item -ItemType Directory -Force -Path "src\main\resources\static"
   
   # 复制构建文件
   Copy-Item -Path "frontend\dist\*" -Destination "src\main\resources\static\" -Recurse -Force
   ```
   
   **Linux/Mac:**
   ```bash
   # 创建静态资源目录
   mkdir -p src/main/resources/static
   
   # 复制构建文件
   cp -r frontend/dist/* src/main/resources/static/
   ```

3. **配置 Spring Boot 静态资源（可选）**
   
   如果需要自定义静态资源路径，可以在 `application.properties` 中添加：
   ```properties
   # 静态资源路径
   spring.web.resources.static-locations=classpath:/static/
   spring.web.resources.add-mappings=true
   ```

4. **配置路由回退（重要）**
   
   由于前端使用 React Router（如果使用），需要配置 Spring Boot 将所有非 API 请求回退到 `index.html`。
   
   创建配置类 `src/main/java/com/example/teamdining/config/WebConfig.java`：
   ```java
   package com.example.teamdining.config;
   
   import org.springframework.context.annotation.Configuration;
   import org.springframework.core.io.ClassPathResource;
   import org.springframework.core.io.Resource;
   import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
   import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
   import org.springframework.web.servlet.resource.PathResourceResolver;
   
   import java.io.IOException;
   
   @Configuration
   public class WebConfig implements WebMvcConfigurer {
       
       @Override
       public void addResourceHandlers(ResourceHandlerRegistry registry) {
           registry.addResourceHandler("/**")
                   .addResourceLocations("classpath:/static/")
                   .resourceChain(true)
                   .addResolver(new PathResourceResolver() {
                       @Override
                       protected Resource getResource(String resourcePath, Resource location) throws IOException {
                           Resource requestedResource = location.createRelative(resourcePath);
                           return requestedResource.exists() && requestedResource.isReadable() 
                                   ? requestedResource 
                                   : new ClassPathResource("/static/index.html");
                       }
                   });
       }
   }
   ```

5. **重新启动后端**
   ```bash
   mvn spring-boot:run
   ```

6. **访问应用**
   - 前端和后端都在 `http://localhost:8080`
   - API 请求：`http://localhost:8080/api/**`
   - 前端页面：`http://localhost:8080/`

### 方式2：独立部署（Nginx）

如果希望前后端分离部署，可以使用 Nginx 作为前端服务器。

#### 步骤

1. **构建前端**
   ```bash
   cd frontend
   npm install
   npm run build
   ```

2. **配置 Nginx**
   
   创建 `nginx.conf`：
   ```nginx
   server {
       listen 80;
       server_name localhost;
       
       # 前端静态文件
       root /path/to/frontend/dist;
       index index.html;
       
       # 前端路由回退
       location / {
           try_files $uri $uri/ /index.html;
       }
       
       # API 代理到后端
       location /api {
           proxy_pass http://localhost:8080;
           proxy_set_header Host $host;
           proxy_set_header X-Real-IP $remote_addr;
           proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
       }
   }
   ```

3. **启动 Nginx**
   ```bash
   nginx -c /path/to/nginx.conf
   ```

---

## 图片资源说明

### 图片来源

**不需要手动添加图片！** 前端显示的商户图片来自后端数据：

1. **爬虫数据**：从美团等平台爬取的商户数据包含 `imageUrl` 字段
2. **数据库数据**：商户表中的 `image_url` 字段
3. **内存数据**：示例数据中的图片 URL

### 图片显示逻辑

前端代码（`frontend/src/App.jsx`）会自动处理图片：

```jsx
{m.imageUrl && (
  <img 
    src={m.imageUrl} 
    alt={m.name}
    className="merchant-image"
    onError={(e) => { e.target.style.display = 'none'; }}
  />
)}
```

- 如果商户有 `imageUrl`，则显示图片
- 如果图片加载失败，自动隐藏（`onError` 处理）

### 添加示例图片（可选）

如果需要在开发时测试图片显示，可以：

1. **创建图片目录**
   ```bash
   mkdir -p frontend/public/images
   ```

2. **添加示例图片**
   - 将图片文件放入 `frontend/public/images/`
   - 在开发模式下，可以通过 `/images/xxx.jpg` 访问

3. **修改示例数据**
   
   在 `InMemoryStore` 或数据库中添加图片 URL：
   ```java
   merchant.setImageUrl("http://localhost:5173/images/merchant1.jpg");
   // 或使用相对路径（生产环境）
   merchant.setImageUrl("/images/merchant1.jpg");
   ```

### 图片存储建议

**生产环境推荐方案**：

1. **对象存储服务**（推荐）
   - 阿里云 OSS
   - 腾讯云 COS
   - AWS S3
   - 将图片上传到对象存储，获取 URL 存入数据库

2. **CDN**
   - 使用 CDN 加速图片访问
   - 配置图片缓存策略

3. **本地存储**（不推荐生产环境）
   - 将图片存储在 `src/main/resources/static/images/`
   - 仅适合小规模应用

---

## 常见问题

### 1. npm install 失败

**问题**：网络连接超时或依赖下载失败

**解决方案**：
```bash
# 使用国内镜像
npm install --registry=https://registry.npmmirror.com

# 或配置全局镜像
npm config set registry https://registry.npmmirror.com
```

### 2. 前端无法连接后端

**问题**：`http://localhost:5173` 无法访问 API

**解决方案**：
1. 检查后端是否运行在 `http://localhost:8080`
2. 检查 `vite.config.js` 中的代理配置
3. 检查 `CorsConfig.java` 中的 CORS 设置

### 3. 构建后页面空白

**问题**：构建后的页面显示空白或 404

**解决方案**：
1. 检查是否配置了路由回退（见[生产模式部署](#方式1部署到-spring-boot推荐)）
2. 检查浏览器控制台的错误信息
3. 确认静态文件已正确复制到 `src/main/resources/static/`

### 4. 图片不显示

**问题**：商户图片无法加载

**解决方案**：
1. 检查商户数据中是否有 `imageUrl` 字段
2. 检查图片 URL 是否可访问（可能是跨域问题）
3. 检查浏览器控制台的网络请求错误

### 5. 端口被占用

**问题**：`Port 5173 is already in use`

**解决方案**：
```bash
# Windows: 查找占用端口的进程
netstat -ano | findstr :5173

# 关闭进程
taskkill /PID <进程ID> /F

# 或修改 vite.config.js 中的端口
server: {
  port: 5174  // 改为其他端口
}
```

---

## 快速启动脚本

### Windows (`start-frontend.bat`)

```batch
@echo off
echo 启动前端开发服务器...
cd frontend
if not exist node_modules (
    echo 安装依赖...
    call npm install --registry=https://registry.npmmirror.com
)
echo 启动开发服务器...
call npm run dev
pause
```

### Linux/Mac (`start-frontend.sh`)

```bash
#!/bin/bash
echo "启动前端开发服务器..."
cd frontend
if [ ! -d "node_modules" ]; then
    echo "安装依赖..."
    npm install --registry=https://registry.npmmirror.com
fi
echo "启动开发服务器..."
npm run dev
```

---

## 总结

- **开发环境**：使用 `npm run dev`，访问 `http://localhost:5173`
- **生产环境**：构建后部署到 Spring Boot 静态资源目录，访问 `http://localhost:8080`
- **图片资源**：不需要手动添加，来自后端数据（爬虫或数据库）
- **推荐方案**：开发时使用开发模式，生产时使用 Spring Boot 一体化部署

如有其他问题，请参考项目文档或提交 Issue。

