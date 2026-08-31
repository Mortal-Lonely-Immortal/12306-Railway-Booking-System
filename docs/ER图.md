# E-R 图（实体关系图）

## 核心业务 E-R 图

```mermaid
erDiagram
    train_province ||--o{ train_city : "1:N"
    train_city ||--o{ train_station : "1:N"
    
    train_number ||--o{ train_number_detail : "1:N 经停明细"
    train_station ||--o{ train_number_detail : "从站"
    train_station ||--o{ train_number_detail : "到站"
    
    train_user ||--o{ train_user_traveller : "1:N 绑定"
    train_traveller ||--o{ train_user_traveller : "1:N 被绑定"
    
    train_user ||--o{ train_order : "1:N 下单"
    train_number ||--o{ train_order : "1:N 车次订单"
    train_station ||--o{ train_order : "出发站"
    train_station ||--o{ train_order : "到达站"
    
    train_order ||--o{ train_order_detail : "1:N 订单明细"
    train_traveller ||--o{ train_order_detail : "1:N 乘车人票"
    
    train_number ||--o{ train_seat : "1:N 车次座位"
    train_seat }o--|| train_station : "出发/到达"

    train_province {
        int id PK "省份ID"
        varchar name "省份名称"
        varchar short_name "简称"
    }

    train_city {
        int id PK "城市ID"
        varchar name "城市名称"
        int province_id FK "所属省份"
    }

    train_station {
        int id PK "车站ID"
        varchar name "车站名称"
        int city_id FK "所属城市"
    }

    train_number {
        int id PK "车次ID"
        varchar name "车次号"
        int from_station_id FK "始发站"
        int to_station_id FK "终点站"
        varchar train_type "车型"
        smallint type "1高铁2动车3特快4普快"
        int seat_num "座位总数"
    }

    train_number_detail {
        bigint id PK
        int train_number_id FK "车次ID"
        int from_station_id FK "出发站"
        int to_station_id FK "到达站"
        int station_index "站序"
        int relative_minute "相对出发分钟"
        int wait_minute "到站等待分钟"
        varchar money "票价段"
    }

    train_user {
        bigint id PK "用户ID"
        varchar name "姓名"
        varchar password "密码(BCrypt)"
        varchar telephone "手机号(唯一)"
        varchar mail "邮箱"
        int status "0申请1通过2禁用"
        varchar real_name "真实姓名"
        varchar id_number "身份证号"
        int verify_status "认证状态"
    }

    train_traveller {
        bigint id PK "乘车人ID"
        varchar name "姓名"
        tinyint adult_flag "0儿童1成人"
        varchar id_number "身份证号"
    }

    train_user_traveller {
        bigint id PK
        bigint user_id FK "用户ID"
        bigint traveller_id FK "乘车人ID"
    }

    train_order {
        bigint id PK
        varchar order_id UK "订单号"
        varchar ticket "日期"
        bigint user_id FK "用户ID"
        int train_number_id FK "车次ID"
        int from_station_id FK "出发站"
        int to_station_id FK "到达站"
        datetime train_start "发车时间"
        datetime train_end "到达时间"
        int total_money "总金额(分)"
        int status "10待支20已付30取消40退款"
        datetime expire_time "支付截止时间"
    }

    train_order_detail {
        bigint id PK
        varchar order_id FK "子订单号"
        varchar parent_order_id FK "主订单号"
        bigint traveller_id FK "乘车人ID"
        int carriage_number "车厢号"
        int row_number "排号"
        int seat_number "座位号"
        int seat_level "0特等1一等2二等3无座"
        int money "票价"
        int status "同主订单"
    }

    train_seat {
        bigint id PK
        varchar ticket "日期"
        int train_number_id FK "车次ID"
        int carriage_number "车厢号"
        int row_number "排号"
        int seat_number "座位号"
        int seat_level "座位等级"
        int status "0初始1放票2锁定3售出"
        int from_station_id FK
        int to_station_id FK
    }

    sys_user {
        int id PK "管理员ID"
        varchar username "用户名"
        varchar password "密码"
        varchar telephone "手机号"
        varchar mail "邮箱"
        int dept_id "部门ID"
        int status "状态"
        int role "角色1=管理员"
    }
```

## 数据库分库架构

```
┌────────────── test1 ──────────────┐
│ train_province  train_city        │
│ train_station   train_number      │
│ train_number_detail               │
│ train_user      train_traveller   │
│ train_user_traveller  sys_user    │
└───────────────────────────────────┘

┌────── t_train_order ──────┐
│ train_order               │
│ train_order_detail        │
└───────────────────────────┘

┌─ db_seat_1 ─┐ ┌─ db_seat_2 ─┐ ┌─ db_seat_3 ─┐ ┌─ db_seat_4 ─┐ ┌─ db_seat_5 ─┐
│ train_seat  │ │ train_seat  │ │ train_seat  │ │ train_seat  │ │ train_seat  │
│ (分片1)     │ │ (分片2)     │ │ (分片3)     │ │ (分片4)     │ │ (分片5)     │
└─────────────┘ └─────────────┘ └─────────────┘ └─────────────┘ └─────────────┘
```

## 核心数据流

```
用户注册 → train_user
    ↓
登录(BCrypt验证) → Session
    ↓
查询车次 → ES检索 → Redis缓存(TN_*) → MySQL查座位
    ↓
下单 → 锁定座位(db_seat_*) → 创建订单(train_order) → 发送MQ延时消息
    ↓
支付(模拟) → 更新订单状态 → Canal同步 → Redis/ES更新
    ↓
超时未支付 → RabbitMQ死信队列 → 自动取消 → 释放座位
```
