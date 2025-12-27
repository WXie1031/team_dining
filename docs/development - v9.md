# Development - v9 概览

## 概述

v9版本专注于团队管理的完整实现和用户体验优化，实现了团队持久化、邀请机制、申请审批流程以及美团授权集成。本版本将团队管理从内存存储升级为数据库持久化，并提供了完整的团队生命周期管理功能。

## 主要变更

### 1. 团队持久化管理  **高优先级**

#### 1.1 数据库存储
- **实现**：团队数据从内存存储迁移到MySQL数据库
- **核心实体**：
  - `TeamEntity`：团队基本信息（ID、名称、创建者、状态）
  - `TeamMemberEntity`：团队成员关系
  - `TeamInvitationEntity`：邀请链接管理
  - `TeamApplicationEntity`：加入申请记录
- **团队状态**：
  - `ACTIVE`：活跃团队
  - `DISSOLVED`：已解散团队
- **功能**：
  - 团队创建后持久化到数据库
  - 刷新页面后自动恢复当前团队
  - 支持团队列表查询和筛选

#### 1.2 团队列表功能
- **API**：`GET /api/team/list` - 获取所有活跃团队
- **前端显示**：
  - 自动加载所有活跃团队
  - 点击选择团队
  - 当前团队高亮显示
  - 显示团队基本信息（名称、ID、成员数、创建者）

### 2. 邀请入队机制  **高优先级**

#### 2.1 邀请链接生成
- **实现**：`POST /api/team/{teamId}/invite/link`
- **功能**：
  - 生成唯一邀请token
  - 创建邀请记录（包含过期时间）
  - 返回完整邀请URL
- **配置**：
  ```properties
  app.base-url=http://localhost:206
  app.invitation.expire-hours=168  # 默认7天
  ```
- **邀请链接格式**：
  ```
  http://localhost:206/api/team/invite/join?token=xxx
  ```

#### 2.2 通过邀请链接加入
- **流程**：
  1. 用户访问邀请链接
  2. 自动跳转到授权页面
  3. 进行美团授权
  4. 确认订单爬取
  5. 自动加入团队
- **验证**：
  - 检查邀请token有效性
  - 检查过期时间
  - 检查是否已使用
  - 标记邀请为已使用

### 3. 美团授权集成  **高优先级**

#### 3.1 授权会话管理
- **实现**：`AuthService` 和 `AuthController`
- **核心实体**：
  - `AuthSessionEntity`：授权会话
  - `UserEntity`：用户信息
- **会话状态**：
  - `PENDING`：待授权
  - `MEITUAN_AUTHED`：已授权美团
  - `CONSENT_GIVEN`：已确认订单爬取
  - `COMPLETED`：授权完成
- **会话过期**：默认1小时（可配置）

#### 3.2 授权流程
- **步骤1**：创建授权会话
  - `POST /api/auth/session?inviteToken=xxx`
  - 返回sessionToken和授权页面URL
- **步骤2**：提交美团Cookie
  - `POST /api/auth/meituan?sessionToken=xxx`
  - 提取用户信息（用户名、头像）
  - 创建或更新用户记录
- **步骤3**：确认订单爬取
  - `POST /api/auth/order-consent?sessionToken=xxx&consent=true`
  - 如果同意，触发用户特征爬取
- **步骤4**：完成授权并加入团队
  - `POST /api/auth/complete?sessionToken=xxx`
  - 自动加入团队（如果有邀请token）
  - 标记邀请为已使用

#### 3.3 用户信息提取
- **实现**：`MeituanAuthService`
- **功能**：
  - 从美团Cookie提取用户信息
  - 访问美团个人中心页面
  - 解析用户名和头像
  - 自动创建用户记录

### 4. 团队申请与审批  **中优先级**

#### 4.1 申请加入团队
- **API**：`POST /api/team/{teamId}/apply`
- **功能**：
  - 用户提交加入申请
  - 包含申请理由（可选）
  - 防止重复申请
  - 检查是否已是成员
- **申请状态**：
  - `PENDING`：待审批
  - `APPROVED`：已通过
  - `REJECTED`：已拒绝

#### 4.2 审批申请
- **API**：
  - `GET /api/team/{teamId}/applications?creatorId=xxx` - 获取待审批申请
  - `POST /api/team/application/{applicationId}/review` - 审批申请
- **功能**：
  - 仅创建者可以审批
  - 批准后自动添加成员
  - 拒绝后标记为已拒绝
  - 记录审批者和审批时间

### 5. 团队解散与成员管理  **中优先级**

#### 5.1 解散团队
- **API**：`POST /api/team/{teamId}/dissolve?creatorId=xxx`
- **功能**：
  - 仅创建者可以解散
  - 更新团队状态为DISSOLVED
  - 删除所有成员关系
  - 拒绝所有待审批申请
  - 使所有邀请链接失效

#### 5.2 离开团队
- **API**：`DELETE /api/team/{teamId}/member/{userId}`
- **功能**：
  - 用户主动离开团队
  - 创建者不能离开（需先解散）
  - 删除成员关系

#### 5.3 踢掉成员
- **API**：`DELETE /api/team/{teamId}/member/{targetUserId}/kick?creatorId=xxx`
- **功能**：
  - 仅创建者可以踢人
  - 不能踢自己
  - 删除成员关系

### 6. 营业时间自动过滤  **中优先级**

#### 6.1 自动时间获取
- **实现**：`ScoringService.isMerchantOpen()`
- **功能**：
  - 如果未提供timeSlot，自动使用当前时间
  - 默认时间窗口：当前时间 + 2小时
  - 时区：Asia/Shanghai
- **示例**：
  ```java
  // 如果timeSlot为null，自动使用当前时间
  LocalTime now = LocalTime.now(ZoneId.of("Asia/Shanghai"));
  LocalTime twoHoursLater = now.plusHours(2);
  String timeSlot = String.format("%02d:%02d/%02d:%02d", 
      now.getHour(), now.getMinute(), 
      twoHoursLater.getHour(), twoHoursLater.getMinute());
  ```

#### 6.2 商户过滤
- **功能**：
  - 检查商户是否在指定时间窗口内营业
  - 不营业的商户评分设为0
  - 自动从结果中过滤掉
- **实现**：
  - 解析商户营业时间
  - 检查时间窗口是否与营业时间重叠
  - 返回是否营业

## 新增服务类

### 核心服务
1. **AuthService**：授权流程管理
2. **MeituanAuthService**：美团授权和用户信息提取
3. **TeamService**（增强）：
   - `listActiveTeams()`：获取所有活跃团队
   - `applyToJoinTeam()`：申请加入团队
   - `reviewApplication()`：审批申请
   - `dissolveTeam()`：解散团队
   - `removeMember()`：离开团队
   - `kickMember()`：踢掉成员

### 实体类
1. **TeamEntity**（增强）：添加status字段
2. **TeamInvitationEntity**：邀请链接管理
3. **TeamApplicationEntity**：加入申请
4. **AuthSessionEntity**：授权会话
5. **UserEntity**：用户信息

### 前端组件
1. **AuthPage.jsx**：授权流程页面
   - 多步骤授权流程
   - 美团Cookie输入
   - 订单爬取确认
   - 授权完成提示

## 数据库变更

### 新增表
1. **team_invitation**：邀请链接表
   - token（主键）
   - team_id、creator_id
   - created_at、expires_at
   - used_at、used_by_user_id、is_used

2. **team_application**：申请加入表
   - id（主键）
   - team_id、user_id（applicant_id）
   - message、status
   - created_at、reviewed_at、reviewer_id

3. **auth_session**：授权会话表
   - session_token（主键）
   - invite_token、user_id
   - meituan_cookie、order_crawl_consent
   - status、created_at、expires_at

4. **app_user**：用户表
   - id（主键）
   - username、avatar_url
   - meituan_authorized、meituan_cookie
   - order_crawl_consent
   - created_at、updated_at

### 表结构变更
1. **team表**：
   - 新增`status`字段（VARCHAR(32)，默认'ACTIVE'）

### 迁移脚本
- `docs/database_migration_team_status.sql`：团队状态和申请表迁移
- `docs/database_migration_team_status_safe.sql`：安全版本（自动检查字段是否存在）

## 配置项变更

### 新增配置
```properties
# 应用基础URL（用于生成邀请链接）
app.base-url=http://localhost:206

# 邀请链接过期时间（小时，默认7天）
app.invitation.expire-hours=168

# 授权会话过期时间（小时，默认1小时）
app.auth.session-expire-hours=1
```

## API接口变更

### 新增接口

#### 团队管理
- `GET /api/team/list` - 获取所有活跃团队
- `POST /api/team/{teamId}/apply` - 申请加入团队
- `GET /api/team/{teamId}/applications?creatorId=xxx` - 获取待审批申请
- `POST /api/team/application/{applicationId}/review` - 审批申请
- `POST /api/team/{teamId}/dissolve?creatorId=xxx` - 解散团队
- `DELETE /api/team/{teamId}/member/{userId}` - 离开团队
- `DELETE /api/team/{teamId}/member/{targetUserId}/kick?creatorId=xxx` - 踢掉成员

#### 邀请链接
- `POST /api/team/{teamId}/invite/link?creatorId=xxx` - 生成邀请链接
- `GET /api/team/invite/join?token=xxx` - 通过邀请链接加入（重定向到授权页）

#### 授权流程
- `POST /api/auth/session?inviteToken=xxx` - 创建授权会话
- `GET /api/auth/session?sessionToken=xxx` - 获取授权会话
- `POST /api/auth/meituan?sessionToken=xxx` - 提交美团Cookie
- `POST /api/auth/order-consent?sessionToken=xxx&consent=true` - 确认订单爬取
- `POST /api/auth/complete?sessionToken=xxx` - 完成授权并加入团队

### 接口增强
- `POST /api/merchants/score` - 自动过滤不营业的商户
- `POST /api/merchants/score/external` - 自动过滤不营业的商户
- `GET /api/merchants/rank` - 自动过滤不营业的商户

## 前端变更

### 新增功能
1. **团队列表显示**：
   - 自动加载所有活跃团队
   - 点击选择团队
   - 当前团队高亮显示

2. **申请加入团队**：
   - 选择团队下拉框
   - 填写用户ID和申请理由
   - 提交申请

3. **审批申请**（创建者可见）：
   - 显示待审批申请列表
   - 批准/拒绝按钮
   - 申请详情（申请人、理由、时间）

4. **解散团队**：
   - 创建者可见的解散按钮
   - 确认对话框
   - 解散后自动刷新列表

5. **授权页面**（`AuthPage.jsx`）：
   - 多步骤授权流程
   - 美团Cookie输入
   - 订单爬取确认
   - 授权完成提示

### UI改进
- 团队列表卡片式展示
- 当前团队高亮显示
- 申请表单和审批列表
- 解散团队按钮（仅创建者可见）
- 离开团队功能
- 踢掉成员功能

## 使用示例

### 1. 创建团队并生成邀请链接
```javascript
// 1. 创建团队
const team = await createTeam({
  name: "周五聚餐团",
  creatorId: "user001"
});

// 2. 生成邀请链接
const result = await generateInvitationLink(team.id, "user001");
console.log(result.inviteUrl);
// http://localhost:206/api/team/invite/join?token=xxx
```

### 2. 通过邀请链接加入团队
```
用户访问：http://localhost:206/api/team/invite/join?token=xxx
自动跳转到授权页面，完成授权后自动加入团队
```

### 3. 申请加入团队
```javascript
// 申请加入
await applyToJoinTeam(teamId, "user002", "我想加入这个团队");

// 创建者审批
const applications = await getPendingApplications(teamId, "user001");
await reviewApplication(applicationId, "user001", true); // 批准
```

### 4. 团队管理
```javascript
// 解散团队（仅创建者）
await dissolveTeam(teamId, "user001");

// 离开团队
await leaveTeam(teamId, "user002");

// 踢掉成员（仅创建者）
await kickMember(teamId, "user001", "user002");
```

### 5. 授权流程
```javascript
// 1. 创建授权会话
const session = await createAuthSession(inviteToken);
// 返回: { sessionToken, authUrl }

// 2. 提交美团Cookie
const userInfo = await submitMeituanAuth(sessionToken, meituanCookie);
// 返回: { userId, username, avatarUrl }

// 3. 确认订单爬取
await confirmOrderCrawl(sessionToken, true);

// 4. 完成授权
const result = await completeAuthAndJoinTeam(sessionToken);
// 返回: { userId, teamId, team }
```

## 数据库迁移

### 执行迁移脚本
```bash
# 方法1：使用PowerShell脚本（推荐）
.\run-migration.ps1

# 方法2：使用MySQL命令行
mysql -u root -p teamdining < docs/database_migration_team_status.sql

# 方法3：在MySQL中执行
source docs/database_migration_team_status.sql
```

### 验证迁移
```sql
-- 检查team表的status字段
SHOW COLUMNS FROM team LIKE 'status';

-- 检查team_application表
SHOW TABLES LIKE 'team_application';
DESCRIBE team_application;

-- 检查team_invitation表
SHOW TABLES LIKE 'team_invitation';
DESCRIBE team_invitation;
```

## 最佳实践

### 1. 团队管理
- 创建团队时使用有意义的团队名称
- 定期清理已解散的团队（可选）
- 使用邀请链接邀请新成员
- 及时审批加入申请

### 2. 邀请链接
- 邀请链接默认7天过期
- 每个邀请链接只能使用一次
- 分享邀请链接时提醒用户及时使用

### 3. 授权流程
- 确保美团Cookie有效
- 提醒用户授权订单爬取的好处
- 授权会话1小时后过期，需重新授权

### 4. 团队解散
- 解散前确认所有成员已通知
- 解散后无法恢复，需谨慎操作
- 解散后所有邀请链接自动失效

## 待实现功能（后续版本）

### 高优先级
1. ⚠️ 团队权限管理 - **待实现**（建议v10实现）
2. ⚠️ 团队消息通知 - **待实现**（建议v10实现）
3. ⚠️ 团队活动历史 - **待实现**（建议v10实现）

### 中优先级
1. ⚠️ 团队搜索和筛选 - **待实现**
2. ⚠️ 团队统计信息 - **待实现**
3. ⚠️ 批量操作（批量审批等）- **待实现**
4. ⚠️ 团队模板 - **待实现**

## 升级指南

### 从v8升级到v9

1. **执行数据库迁移**：
   ```bash
   # 执行迁移脚本
   mysql -u root -p teamdining < docs/database_migration_team_status.sql
   ```

2. **更新配置**：
   - 添加新的配置项到`application.properties`
   - 配置`app.base-url`（用于生成邀请链接）
   - 配置邀请链接过期时间

3. **前端更新**：
   - 更新`frontend/src/api.js`（新增API调用）
   - 更新`frontend/src/App.jsx`（新增UI功能）
   - 新增`frontend/src/AuthPage.jsx`（授权页面）

4. **测试验证**：
   - 验证团队创建和持久化
   - 验证邀请链接生成和使用
   - 验证授权流程
   - 验证申请和审批流程
   - 验证团队解散功能

## 性能影响

### 正面影响
- 团队数据持久化，刷新页面不丢失
- 邀请链接机制简化加入流程
- 自动过滤不营业商户，提高推荐准确性

### 需要注意
- 数据库查询增加（团队列表、申请列表等）
- 授权流程增加多个API调用
- 建议添加数据库索引优化查询性能

## 总结

v9版本实现了完整的团队管理功能，将系统从内存存储升级为数据库持久化：

1. **团队持久化**：团队数据存储在数据库，刷新页面不丢失
2. **邀请机制**：通过邀请链接简化加入流程
3. **授权集成**：集成美团授权，自动创建用户
4. **申请审批**：完整的申请和审批流程
5. **成员管理**：支持离开、踢人、解散等操作
6. **时间过滤**：自动过滤不营业的商户

系统现在具备了完整的团队生命周期管理能力，可以支持实际生产使用。

