# next12306 — 12306 火车票预订系统

## 项目概述
仿 12306 铁路售票系统，多模块 Maven 项目，支持车次查询、座位预订、订单交易、Agent 智能订票、数据分析仪表盘。

## 模块结构

| 模块 | 端口 | 职责 |
|------|------|------|
| `common/` | — | 共享 Model、DAO/Mapper、DTO、工具类 |
| `frontend/` | 8081 | 用户端：车次搜索、登录注册、订票下单、Agent 对话 |
| `backend/` | 8082 | 管理端：数据分析仪表盘、车次/车站管理、admin 页面 |
| `sync/` | — | Canal→Redis/ES 实时同步守护进程 |

## 技术栈
- **Java 17** + **Spring Boot 2.7.18**（WAR 部署）
- **MyBatis**（Mapper XML，跨表 JOIN 用 resultType=HashMap）
- **MySQL**（主库 test1 + 订单库 t_train_order + 座位分库 db_seat_1~5）
- **Redis**（JedisPool 直连，缓存车次详情 TN_*、座位状态、座位计数）
- **Elasticsearch 6.2.4**（REST API，索引 index-station-number，车次全文检索）
- **RabbitMQ**（死信队列 + TTL 实现 30 分钟订单超时取消）
- **Canal**（MySQL binlog 订阅→实时推 Redis/ES）
- **前端**：JSP + Vue 3 CDN + Chart.js CDN（无 npm 构建）

## 环境准备

```bash
# 设置环境变量（或写入 ~/.bashrc）
export MYSQL_USER=your_mysql_user
export MYSQL_PASSWORD=your_mysql_password
export DEEPSEEK_API_KEY=sk-your_deepseek_api_key

# 依赖服务（需自行安装并启动）
# - MySQL 8.0 (localhost:3306)
# - Redis (localhost:6379)
# - Elasticsearch 6.2.4 (localhost:9200)
# - RabbitMQ (localhost:5672)
# - ZooKeeper (localhost:2181)
# - Canal Server (localhost:11111)
```

## 前后端对应关系
- 前端页面：`frontend/src/main/webapp/WEB-INF/views/pages/`
- 前端 Controller：`frontend/src/main/java/com/next/controller/`
- 前端 Service：`frontend/src/main/java/com/next/service/`
- 后端页面：`backend/src/main/webapp/WEB-INF/views/`
- 后端 Controller：`backend/src/main/java/com/next/controller/`
- 共享 Mapper XML：`common/src/main/resources/mappers/`

## 常用命令
```bash
# 单独启动用户端（frontend :8081）
cd frontend && mvn spring-boot:run

# 单独启动管理端（backend :8082）
cd backend && mvn spring-boot:run

# 单独启动 Canal 同步守护进程（sync）
cd sync && mvn spring-boot:run

# 测试数据分析接口
curl "http://localhost:8082/admin/analytics/byHour.json?date=2026-06-12"

# 测试 Agent 接口
curl -X POST "http://localhost:8081/front/agent/query.json" -d "query=帮我订明天从三亚到东方最便宜的票"
```

## 架构要点
- **搜索链路**：ES 全文检索车次 → Redis 缓存车次详情 → MySQL 分库查询座位余量
- **同步链路**：MySQL binlog → Canal → Redis（HSET/HINCRBY 原子更新座位）+ ES（MultiGet/Bulk 批量索引）
- **订单超时**：RabbitMQ 死信队列，订单创建后 30 分钟未支付自动取消
- **省市区三级联动**：MyBatis 三表 JOIN + resultType=HashMap + computeIfAbsent 树形组装
