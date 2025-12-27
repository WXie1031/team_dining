# Node.js 安装指南

## Windows 安装（推荐）

### 方式1：使用 winget（最简单）

1. **以管理员身份打开 PowerShell**
   ```powershell
   # 检查 winget 是否可用
   winget --version
   ```

2. **安装 Node.js**
   ```powershell
   winget install OpenJS.NodeJS
   ```

3. **验证安装**
   ```powershell
   # 重新打开 PowerShell
   node -v
   npm -v
   ```

### 方式2：从官网下载（推荐新手）

1. **访问 Node.js 官网**
   - 打开 https://nodejs.org/
   - 下载 **LTS 版本**（长期支持版本，推荐）

2. **运行安装程序**
   - 双击下载的 `.msi` 文件
   - **重要**：安装时确保勾选 **"Add to PATH"** 选项
   - 按照提示完成安装

3. **验证安装**
   ```cmd
   # 重新打开 CMD 或 PowerShell
   node -v
   npm -v
   ```

### 方式3：使用 Chocolatey

1. **安装 Chocolatey**（如果未安装）
   ```powershell
   # 以管理员身份运行 PowerShell
   Set-ExecutionPolicy Bypass -Scope Process -Force
   [System.Net.ServicePointManager]::SecurityProtocol = [System.Net.ServicePointManager]::SecurityProtocol -bor 3072
   iex ((New-Object System.Net.WebClient).DownloadString('https://community.chocolatey.org/install.ps1'))
   ```

2. **安装 Node.js**
   ```powershell
   choco install nodejs
   ```

3. **验证安装**
   ```powershell
   node -v
   npm -v
   ```

---

## 常见问题

### 问题1：`'node' is not recognized as an internal or external command`

**原因**：Node.js 未添加到 PATH 环境变量

**解决方案**：

1. **检查 Node.js 是否已安装**
   ```powershell
   # 查找 Node.js 安装位置
   dir "C:\Program Files\nodejs\node.exe"
   # 或
   dir "C:\Program Files (x86)\nodejs\node.exe"
   ```

2. **手动添加到 PATH**
   - 右键"此电脑" → 属性
   - 点击"高级系统设置"
   - 点击"环境变量"
   - 在"系统变量"中找到 `Path`，点击"编辑"
   - 点击"新建"，添加 Node.js 安装路径：
     - `C:\Program Files\nodejs\`
     - 或 `C:\Program Files (x86)\nodejs\`
   - 点击"确定"保存
   - **重新打开命令行窗口**

3. **或重新安装 Node.js**
   - 卸载现有 Node.js
   - 重新下载安装，**确保勾选 "Add to PATH"**

### 问题2：npm 命令未找到

**原因**：npm 应该随 Node.js 一起安装，如果找不到可能是安装不完整

**解决方案**：
1. 重新安装 Node.js（使用官网安装包）
2. 检查 `C:\Program Files\nodejs\` 目录下是否有 `npm.cmd`

### 问题3：版本过旧

**检查当前版本**：
```powershell
node -v
npm -v
```

**升级 Node.js**：
- 下载最新 LTS 版本重新安装
- 或使用 nvm-windows 管理多个版本

---

## 使用 nvm-windows 管理多个版本（高级）

如果需要管理多个 Node.js 版本，可以使用 nvm-windows：

1. **下载 nvm-windows**
   - 访问 https://github.com/coreybutler/nvm-windows/releases
   - 下载 `nvm-setup.exe`

2. **安装 nvm-windows**
   - 运行安装程序
   - 按照提示完成安装

3. **使用 nvm**
   ```cmd
   # 安装 Node.js 18
   nvm install 18.17.0
   
   # 使用指定版本
   nvm use 18.17.0
   
   # 查看已安装版本
   nvm list
   
   # 查看可用版本
   nvm list available
   ```

---

## 验证安装成功

安装完成后，运行以下命令验证：

```powershell
# 检查 Node.js 版本（应显示 v18.x.x 或 v20.x.x）
node -v

# 检查 npm 版本（应显示 9.x.x 或 10.x.x）
npm -v

# 检查安装路径
where node
where npm
```

如果所有命令都能正常执行，说明安装成功！

---

## 下一步

安装完成后，可以：

1. **启动前端开发服务器**
   ```cmd
   start-frontend.bat
   ```

2. **或手动启动**
   ```cmd
   cd frontend
   npm install
   npm run dev
   ```

---

## 参考链接

- Node.js 官网：https://nodejs.org/
- npm 文档：https://docs.npmjs.com/
- nvm-windows：https://github.com/coreybutler/nvm-windows

