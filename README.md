# next12306 — 仿 12306 火车票预订系统

多模块 Spring Boot 项目，支持车次搜索、座位预订、订单交易、AI Agent 智能订票、数据分析仪表盘。

## 技术栈

| 层 | 技术 |
|----|------|
| 语言 | Java 17, Python 3 |
| 框架 | Spring Boot 2.7.18, Spring MVC, MyBatis |
| 数据库 | MySQL 8.0（分库分表：1 主库 + 1 订单库 + 5 座位分库） |
| 缓存 | Redis（JedisPool 直连） |
| 搜索 | Elasticsearch 6.2.4（中文分词 + 拼音检索） |
| 消息队列 | RabbitMQ（死信队列 + TTL 订单超时取消） |
| 同步 | Canal（MySQL binlog → Redis/ES 实时推送） |
| 前端 | JSP + Vue 3 CDN + Chart.js CDN（无 npm 构建） |
| AI | DeepSeek API（Function Calling 意图解析 → 自动下单） |

## 项目结构

```
next12306/
├── common/     # 共享模块：Model、Mapper、DTO、工具类
├── frontend/   # 用户端 :8081 — 搜索、登录、订票、Agent 对话
├── backend/    # 管理端 :8082 — 仪表盘、车次/车站/座位管理
├── sync/       # 同步守护 — Canal → Redis/ES
└── scripts/    # Python 运维脚本
```

## 环境要求

| 服务 | 版本 | 端口 |
|------|------|------|
| JDK | 17+ | — |
| Maven | 3.6+ | — |
| MySQL | 8.0 | 3306 |
| Redis | 5+ | 6379 |
| Elasticsearch | 6.2.4 | 9200 |
| RabbitMQ | 3.8+ | 5672 |
| ZooKeeper | 3.4+ | 2181 |
| Canal Server | 1.1+ | 11111 |

## 快速开始

### 1. 克隆项目

```bash
git clone https://github.com/Mortal-Lonely-Immortal/12306-Railway-Booking-System.git
cd next12306
```

### 2. 启动依赖服务

确保以下服务已启动：
- MySQL（localhost:3306）
- Redis（localhost:6379）
- Elasticsearch（localhost:9200）
- RabbitMQ（localhost:5672）
- ZooKeeper（localhost:2181）
- Canal Server（localhost:11111）

### 3. 创建数据库

用 `schema.sql` 一键创建所有表和数据库：

```bash
mysql -u root -p < backend/src/main/resources/db/schema.sql
```

再导入种子数据：

```bash
cd backend/src/main/resources/db/

# 省市区数据
mysql -u root -p test1 < data_train_city.sql
mysql -u root -p test1 < data_train_station.sql

# 车次及经停站
mysql -u root -p test1 < data_train_number.sql
mysql -u root -p test1 < data_train_number_detail.sql
```

### 4. 配置数据库连接

复制本地配置模板，填入你的数据库密码和 DeepSeek API Key：

```bash
# 四个模块各一份（已自动生成，检查密码是否正确）
# common/src/main/resources/application-local.properties
# backend/src/main/resources/application-local.properties
# frontend/src/main/resources/application-local.properties
# sync/src/main/resources/application-local.properties
```

文件内容：

```properties
MYSQL_USER=root
MYSQL_PASSWORD=你的MySQL密码
```

`frontend` 的额外多一行：

```properties
DEEPSEEK_API_KEY=sk-你的DeepSeek密钥
```

> 这些文件已在 `.gitignore` 中，不会提交到 GitHub。

### 5. 启动应用

```bash
# 先安装 common 模块到本地 Maven 仓库
mvn install -pl common -DskipTests

# 用户端（端口 8081）
cd frontend && mvn spring-boot:run

# 管理端（端口 8082）
cd backend && mvn spring-boot:run

# 同步守护（可选）
cd sync && mvn spring-boot:run -DskipTests
```

或使用一键启动脚本：

```bash
start-all.bat
```

### 6. 访问

| 页面 | 地址 |
|------|------|
| 用户端首页 | http://localhost:8081 |
| 管理后台 | http://localhost:8082/admin/index.page |
| 数据分析 API | http://localhost:8082/admin/analytics/byHour.json?date=2026-06-18 |

## 架构要点

**搜索链路：** ES 全文检索车次 → Redis 缓存车次详情 → MySQL 分库查询座位余量

**同步链路：** MySQL binlog → Canal → Redis（HSET/HINCRBY 原子更新座位）+ ES（MultiGet/Bulk 批量索引）

**订单超时：** RabbitMQ 死信队列，订单创建后 30 分钟未支付自动取消

**分库分表：** 座位按车次 Hash 分 5 库，订单独立库，读写分离

**AI 订票 Agent：** 自然语言输入 → DeepSeek Function Calling 意图解析 → 参数填充 → 自动下单

## 测试 AI Agent

```bash
curl -X POST "http://localhost:8081/front/agent/query.json" \
  -d "query=帮我订明天从三亚到东方最便宜的票"
```

## 常见问题

**Q: 启动报 `${MYSQL_USER}` 无法解析？**
确认 `application-local.properties` 存在且配置了 `MYSQL_USER` / `MYSQL_PASSWORD`。Spring Boot 默认激活 `local` profile，如果文件缺失或值不对会报此错。

**Q: ES 连接失败？**
ES 6.2.4 需要 JDK 8，如果本机是 JDK 17，可能需要单独设置 ES 的 `JAVA_HOME`。或修改 `application-local.properties` 覆盖 ES 地址。

**Q: QQ 占用 8082 端口？**
腾讯 QQ 会占用 8082。关闭 QQ 或在 `application-local.properties` 中加入 `server.port=8083` 修改端口。

**Q: Canal 同步不工作？**
Canal 需要配置 MySQL binlog 为 ROW 格式，且 Canal Server 的 `instance.properties` 需要指向正确的 MySQL 地址。

## License

MIT
