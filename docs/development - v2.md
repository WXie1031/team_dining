# Development - v2 概览

相较 v1，补充了真实地理距离与营业时间匹配两项能力，并将相关字段贯通到后端接口与前端交互。v1 文档保留不变。

## 后端（Java / Spring Boot）
- 数据模型
  - `LocationPoint`：经纬度点。
  - `Merchant` 新增 `lat/lng/openHours`；`UserFeature` 新增 `homeLat/homeLng`。
  - 请求体 `ScoreRequest`、`FilterRequest`、`ExternalScoreRequest` 新增 `timeSlot`、`originLocation`。
- 评分逻辑（`ScoringService`）
  - 真实距离分：Haversine 计算，按距离分段衰减到 0~1。
  - 营业时间匹配分：解析 `openHours` 与 `timeSlot`，覆盖=1，重叠=0.6，不营业=0；缺省时间段不惩罚。
  - 权重新增 `businessHours`（默认 0.06）。
- 数据源示例
  - `InMemoryStore` 为示例商户/用户补充了经纬度与营业时间。
- 接口变更（`MerchantController`）
  - `/api/merchants/score` 与 `/score/external`：可传 `timeSlot`、`originLocation` 参与评分。
  - `/api/merchants/filter`：支持按 `maxDistanceKm`、`timeSlot` 过滤（距离需提供 `originLocation` 或商户坐标；营业时间基于评分逻辑判定）。

## 前端（React + Vite，`frontend/`）
- 队伍打分区：新增用餐时间段、起点经纬度输入，随请求传到 `/score`。
- 筛选区：新增距离上限、时间段、起点经纬度，调用 `/filter`。
- 外部数据打分：新增时间段与起点经纬度，随用户/商户 JSON 一起传到 `/score/external`。

## 运行与调试
- 后端：`mvn spring-boot:run`（8080）。
- 前端：`cd frontend && npm install && npm run dev`，访问 `http://localhost:5173`。
- 示例默认值：时间段 `2025-12-24T19:00/2025-12-24T21:00`，起点 `lat=31.2300, lng=121.4800`。

## 后续可选优化
- 营业时间按周几/节假日拆分；距离衰减阈值配置化。
- 接入真实数据源（美团等）实现 `MerchantDataSource`，带真实经纬度与营业时间。
- 鉴权/队伍校验、LLM 解释、日志与指标按技术设计推进。

