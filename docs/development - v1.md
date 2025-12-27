# Development - v1 概览

本文总结当前实现的功能模块、接口与运行方式（对应 PRD/技术设计 v1）。

## 后端（Java / Spring Boot）
- 插件化数据源
  - `MerchantDataSource` / `UserFeatureDataSource` 接口定义。
  - `InMemoryStore` 作为默认实现，同时负责示例种子数据。
  - 通过 Spring Bean 注入，未来可替换为美团/数据库等实现，无需改控制器。
- 核心服务
  - `ScoringService`：基于口味、距离、消费、口碑、服务、吃腻惩罚的综合评分，保持 PRD 权重。
  - `MerchantController`：
    - `GET /api/merchants`：商户列表（当前为内存示例）。
    - `POST /api/merchants/score`：按 teamId 读取用户特征 & 商户，输出降序评分。
    - `POST /api/merchants/filter`：预算/避雷/包间筛选（与 PRD 个性化筛选对齐）。
    - `POST /api/merchants/score/external`：外部数据/用户自定义商户 + 用户特征的打分入口（用于美团等外部数据）。
- 配置
  - `AppConfig`：注册数据源插件与 `ScoringService`。
  - `CorsConfig`：允许本地前端（localhost:5173）跨域访问 `/api/**`。

## 前端（React + Vite，最小可用示例）
- 位置：`frontend/`
- 能力
  - 队伍打分：输入 teamId（默认内存示例 "Friday Dinner"），可选商户 ID。
  - 条件筛选：预算/避雷商户/避雷菜系/包间。
  - 外部数据打分：粘贴用户特征 JSON 与商户 JSON（如美团抓取结果），调用 `/score/external` 获取排序结果。
- 主要文件
  - `src/App.jsx`：页面逻辑与交互。
  - `src/api.js`：封装后端 API。
  - `src/styles.css`：基础样式。
  - `vite.config.js`：开发代理到 `http://localhost:8080`。

## 运行与调试
- 后端：`mvn spring-boot:run`（端口 8080）。
- 前端：`cd frontend && npm install && npm run dev`，访问 `http://localhost:5173`。
- 外部数据打分：在前端“外部数据打分”区域粘贴 JSON，直接获取综合排序结果。

## 后续扩展建议
- 新增美团数据源：实现 `MerchantDataSource` 调美团 API 并在配置中切换 Bean。
- 距离/时间窗口：按技术设计补充真实地理距离与营业时间判断。
- 鉴权与队伍校验：按 PRD/技术设计加入 JWT/Session 与 team 成员验证。
- LLM 增强：调用大模型微调权重/生成解释，记录 prompt 与 token（技术设计已留出思路）。

