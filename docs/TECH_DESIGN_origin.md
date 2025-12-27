# 团餐推荐 技术设计

## 架构与技术栈
- 前后端分离。后端：Java 服务（Spring Boot）负责API/鉴权/数据聚合；Python 服务（FastAPI）负责特征与评分、可选LLM调用。  
- 数据存储：PostgreSQL/MySQL；缓存：Redis。  
- 前端：任意框架（React/Vue）消费REST API。

## 模块
- Java 服务
  - Controller 层：队伍、用户特征、商户、评分/筛选接口。
  - Service 层：队伍/商户数据聚合，调用 Python 评分服务。
  - Client：调用 Python `/score`、`/rank`、`/filter`。
  - Security：JWT/Session，队伍成员校验。
- Python 服务
  - Feature/Scoring：用户-商户相似度、距离、消费匹配、口碑/服务、吃腻惩罚。
  - LLM 模块（可选）：调用大模型微调权重/生成解释；记录prompt与token。
  - Config：维度权重、惩罚系数可配置。

## 数据模型（示例）
- user(id, name, home_location, home_lat, home_lng, avg_spend, taste_profile JSON, ...)  
- user_consumption(user_id, merchant_id, spend, ts)  
- merchant(id, name, cuisine_tags, price_avg, location, lat, lng, taste_rating, service_rating, open_hours, has_private_room)  
- team(id, name, creator_id); team_member(team_id, user_id)  
- precomputed features缓存：用户口味向量、商户口味向量、距离矩阵（基于经纬度预计算/缓存）、营业时间解析结果（如每天的营业时间段列表）。

## 评分算法（Python）
- 口味匹配：向量余弦/Jaccard；辣甜咸差异映射到0~1。
- 距离分（真实地理距离）：根据用户 home_lat/home_lng 或指定上车点与商户 lat/lng 计算地理距离（如 Haversine），按距离衰减映射到0~1，可配置距离阈值（如 0km→1 分，>Dmax→接近 0 分）。
- 营业时间匹配分：解析 merchant.open_hours 与本次用餐时间段（如 19:00–21:00），若完全覆盖则给高分，边界覆盖/需快吃完则中等分，不在营业时段则降为 0。
- 消费匹配：|用户均价-商户均价|差值映射0~1。
- 口碑/服务：同类商户归一化评分0~1。
- 吃腻惩罚：若用户近N次或30天内到访≥K，对该用户-商户分扣权。
- 汇总：对队伍用户做平均/加权平均（可按活跃度/近期消费），再乘全局权重（其中距离权重/营业时间权重可配置）。
- 可选LLM微调：对权重或单商户附加boost/penalty（±10%），同时输出解释。

## 接口设计（REST，JSON）
- POST `/api/team` 创建队伍 {creatorId, name}
- POST `/api/team/{teamId}/invite` 邀请入队 {inviteeId}
- GET `/api/team/{teamId}/users`
- GET `/api/team/{teamId}/users/features`
- GET `/api/merchants` 查询商户列表（分页/城市/菜系）
- POST `/api/merchants/score` {teamId, merchantIds?, timeSlot?, originLocation?} → 返回因子分+综合分  
  - `timeSlot`：本次用餐时间段（如 "2025-12-24T19:00/2025-12-24T21:00"），用于营业时间匹配；可选。  
  - `originLocation`：上车点或主要集合点坐标，如 {lat, lng}，用于真实距离计算；可选，不传则回退到用户 home_location 坐标。  
- GET `/api/merchants/rank` 获取排序结果（或合并score直接输出排序）
- POST `/api/merchants/filter` {teamId, filters:{budget,distanceKm,avoidMerchants,avoidCuisines,needPrivateRoom,timeSlot,...}} → 过滤后列表（其中 distanceKm 针对真实地理距离；timeSlot 与营业时间过滤配合）。

## LLM Prompt（ReAct，思维链，含80%上下文截断策略）
```
You are an assistant that helps rank restaurants for a dining group.
Use ReAct: think step-by-step, note observations, then give final deltas.

[Context Guard]
- If context length reaches ~80% of model limit, first produce a concise summary of all prior facts (keep IDs, numbers, key weights), then continue reasoning using that summary.

[Inputs]
- Team profile: {{team_profile_json}}
- Merchant candidates: {{merchant_list_json}}
- Current weights (0-1): {{weights_json}}
- Scoring rules: taste match, distance, spend match, taste rating, service rating, "boredom" penalty if user recently visited merchant many times. Optional extras: room availability, time window fit.

[Constraints]
- Keep any weight adjustment within ±10% of given weights.
- Provide per-merchant rationale bullets (max 4, <30 words each).
- Do NOT hallucinate fields; only use provided data.

[ReAct Steps]
1) Reflect on key user taste clusters, spend levels, locations, recent repeats.
2) For each merchant, compute/estimate alignment vs clusters; note penalties.
3) Propose weight deltas (±10%) only if strongly justified; otherwise 0.
4) Output JSON:
{
 "weight_deltas": {"taste": x, "distance": y, ...},
 "merchants": [
   {"id": "...", "notes": ["...","..."], "boost": float in [-0.1,0.1]}
 ]
}
Then stop.
```

## 日志与可观测
- 记录traceId、调用链路、LLM prompt/response、token用量。
- 指标：接口QPS/延迟、评分耗时、缓存命中率。

## 性能与缓存
- 批量评分并行化（Python async或线程池），热门商户特征与用户偏好向量缓存。
- 距离矩阵可按城市分块缓存。

## 安全
- JWT/Session 鉴权；队伍成员访问校验。

## 部署建议
- Java与Python容器化；使用API网关/反向代理；配置中心管理权重/阈值。

