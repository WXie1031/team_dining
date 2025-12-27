# PowerShell 执行策略问题

## 问题

运行PowerShell脚本时出现错误：
```
无法加载文件，因为在此系统上禁止运行脚本
```

## 原因

Windows PowerShell默认的执行策略（ExecutionPolicy）可能设置为`Restricted`，禁止运行所有脚本。

## 解决方案

### 方法1：使用批处理文件（推荐，最简单）

直接使用 `.bat` 文件，不需要修改执行策略：

```cmd
.\fix-maven-java.bat
```

### 方法2：临时绕过执行策略（仅当前会话）

```powershell
# 仅对当前PowerShell会话有效
powershell -ExecutionPolicy Bypass -File .\fix-maven-java.ps1
```

### 方法3：设置执行策略（永久）

#### 仅当前用户（推荐）
```powershell
Set-ExecutionPolicy -ExecutionPolicy RemoteSigned -Scope CurrentUser
```

#### 需要管理员权限（系统级别）
```powershell
# 以管理员身份运行PowerShell
Set-ExecutionPolicy -ExecutionPolicy RemoteSigned -Scope LocalMachine
```

### 方法4：手动执行命令（不需要脚本）

如果不想修改执行策略，可以直接在PowerShell中执行以下命令：

```powershell
# 设置JAVA_HOME
$env:JAVA_HOME = "d:\Program Files\Java\jdk-17"

# 更新PATH
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

# 验证
mvn -version

# 然后运行启动脚本
.\start.bat
```

## 执行策略说明

- **Restricted**：禁止运行所有脚本（默认）
- **RemoteSigned**：可以运行本地脚本，远程脚本需要签名（推荐）
- **Unrestricted**：可以运行所有脚本（不推荐，安全风险）

## 推荐方案

**最简单**：直接使用 `.\fix-maven-java.bat`，不需要任何配置。

