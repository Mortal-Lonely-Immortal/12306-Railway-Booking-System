# next12306 火车票预订系统 — 运行说明

## 一、环境要求

| 组件 | 版本 | 说明 |
|------|------|------|
| JDK | 17 | 项目使用 JDK 17 编译（class version 61.0），JDK 8 无法运行 |
| MySQL | 8.0 | 本地 3306 端口 |
| Redis | 5.0+ | 本地 6379 端口，无密码 |
| Elasticsearch | 6.2.4 | 本地 9200 端口 |
| RabbitMQ | 3.x | 本地 5672 端口，默认 guest 账号 |
| ZooKeeper | 3.x | 本地 2181 端口（Canal 依赖） |
| Canal Server | 1.x | 本地 11111 端口（可选，不启动不影响主流程） |
| Maven | 3.9+ | 用于编译和启动 |

## 二、启动前准备

### 1. 设置环境变量

```bash
export MYSQL_USER=root
export MYSQL_PASSWORD=your_mysql_password
export JAVA_HOME=C:/Users/cbr/.jdks/ms-17.0.18   # JDK 17 路径
```

### 2. 初始化数据库

```bash
# 依次执行建表脚本和测试数据
mysql -u root -p < backend/src/main/resources/db/schema.sql
mysql -u root -p < backend/src/main/resources/db/data_train_city.sql
mysql -u root -p < backend/src/main/resources/db/data_train_station.sql
mysql -u root -p < backend/src/main/resources/db/data_train_number.sql
mysql -u root -p < backend/src/main/resources/db/data_train_number_detail.sql
```

### 3. 编译共享模块

```bash
mvn install -DskipTests -pl common
```

## 三、启动服务

### 启动用户端（端口 8081）

```bash
cd frontend
mvn spring-boot:run
```

访问地址：http://localhost:8081

### 启动管理端（端口 8082）

```bash
cd backend
mvn spring-boot:run
```

访问地址：http://localhost:8082

### 启动 Canal 同步守护进程（可选）

```bash
cd sync
mvn spring-boot:run
```

## 四、默认账号

### 用户端（frontend :8081）

注册即可登录，或使用以下测试账号：

| 角色 | 手机号 | 密码 |
|------|--------|------|
| 普通用户 | 自行注册 | 自行注册 |

### 管理端（backend :8082）

| 角色 | 地址 | 账号 | 说明 |
|------|------|------|------|
| 管理员 | http://localhost:8082/mockLogin.page | 开发测试用，跳过验证直接登录 | 点击后自动以 admin 身份登录后台 |

## 五、核心页面一览

### 用户端 (8081)
| 页面 | 路径 | 功能 |
|------|------|------|
| 首页/车次查询 | `/` | 选择出发站/到达站/日期，查询余票 |
| 我的订单 | 登录后顶部导航 | 查看订单列表、状态、座位信息 |
| 乘车人管理 | 登录后顶部导航 | 添加/管理乘车人 |
| 实名认证 | 登录后顶栏角标 | 提交身份证实名信息 |
| AI 订票助手 | 右下角悬浮按钮 | 自然语言查票、下单 |

### 管理端 (8082)
| 页面 | 路径 | 功能 |
|------|------|------|
| 数据分析仪表盘 | `/admin/index.page` | 概览指标、订单趋势图、状态饼图、车站排行、省份热力图 |
| 车次管理 | `/admin/train/number/list.page` | 车次增删改查 |
| 车站管理 | `/admin/train/station/list.page` | 车站增删改查 |
| 城市管理 | `/admin/train/city/list.page` | 城市增删改查 |
| 座位管理 | `/admin/train/seat/list.page` | 座位查询/生成/发布 |
| 用户管理 | `/admin/train/user/list.page` | 用户增删改查 |

## 六、端口说明

| 端口 | 模块 | 用途 |
|------|------|------|
| 8081 | frontend | 用户端 Web 服务 |
| 8082 | backend | 管理端 Web 服务 |
| 3306 | MySQL | 数据库 |
| 6379 | Redis | 缓存 |
| 9200 | Elasticsearch | 全文检索 |
| 5672 | RabbitMQ | 消息队列 |
| 2181 | ZooKeeper | Canal 协调 |
| 11111 | Canal Server | binlog 同步 |

## 七、已知问题

1. **ES/Canal 未启动**：不影响核心订票流程，仅影响全文检索和实时同步，系统会自动降级到 MySQL 查询
2. **RabbitMQ 未启动**：订单超时自动取消功能不可用，下单仍可正常完成
3. **Redis 未启动**：车次缓存和座位计数功能不可用，系统降级到直接查 MySQL
4. **明文密码历史用户**：BCrypt 升级后，之前明文存储密码的用户需重新注册
5. **数据库测试数据**：`data_train_station.sql` 约 2000+ 条 INSERT，执行可能较慢

## 八、环境变量

| 变量 | 说明 | 示例 |
|------|------|------|
| `MYSQL_USER` | MySQL 用户名 | root |
| `MYSQL_PASSWORD` | MySQL 密码 | 123456 |
| `DEEPSEEK_API_KEY` | DeepSeek API Key（AI 助手可选） | sk-xxxxx |
