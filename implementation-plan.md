# Agent 自动订票 + 数据分析仪表盘 — 实现文档

## 总览

```
数据分析（第1-7步）  →  backend 模块 + common 模块
Agent 订票（第8-11步） →  frontend 模块 + common 模块
```

---

## 第1步：TrainOrderAnalyticsMapper.java

**路径：** `common/src/main/java/com/next/dao/TrainOrderAnalyticsMapper.java`

**做什么：** 订单数据聚合查询接口（MyBatis Mapper 接口）

**三个方法：**

```java
package com.next.dao;

import com.next.dto.OrderAnalyticsDto;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface TrainOrderAnalyticsMapper {

    // 按小时统计订票量
    List<OrderAnalyticsDto> countByHour(@Param("ticket") String ticket);

    // 按出发省统计订票量
    List<OrderAnalyticsDto> countByProvince(@Param("ticket") String ticket);

    // 按出发站统计订票量（TOP 20）
    List<OrderAnalyticsDto> countByStation(@Param("ticket") String ticket);
}
```

---

## 第2步：TrainOrderAnalyticsMapper.xml

**路径：** `common/src/main/resources/mappers/TrainOrderAnalyticsMapper.xml`

**做什么：** 三条聚合 SQL，GROUP BY 不同维度

**三个 SQL 逻辑：**

### 2.1 countByHour
```sql
SELECT HOUR(o.create_time) AS labelKey, COUNT(*) AS orderCount, IFNULL(SUM(o.total_money), 0) AS totalAmount
FROM train_order o
WHERE o.ticket = #{ticket} AND o.status IN (10, 20)
GROUP BY HOUR(o.create_time)
ORDER BY labelKey
```
- `HOUR()` 是 MySQL 时间函数，从 create_time 提取小时（0-23）
- `status IN (10, 20)` = 只统计已支付和待支付的，排除取消/退款
- 返回示例：`[{labelKey: "8", orderCount: 156, totalAmount: 48500}, ...]`

### 2.2 countByProvince
```sql
SELECT p.name AS labelKey, COUNT(*) AS orderCount, IFNULL(SUM(o.total_money), 0) AS totalAmount
FROM train_order o
JOIN train_station s ON o.from_station_id = s.id
JOIN train_city c ON s.city_id = c.id
JOIN train_province p ON c.province_id = p.id
WHERE o.ticket = #{ticket} AND o.status IN (10, 20)
GROUP BY p.id, p.name
ORDER BY orderCount DESC
```
- `from_station_id` → station → city → province 四表 JOIN
- 按 `p.id, p.name` GROUP BY（因为不同省可能同名，加 id 兜底）
- `ORDER BY orderCount DESC` = 订票量从高到低排

### 2.3 countByStation
```sql
SELECT s.name AS labelKey, COUNT(*) AS orderCount, IFNULL(SUM(o.total_money), 0) AS totalAmount
FROM train_order o
JOIN train_station s ON o.from_station_id = s.id
WHERE o.ticket = #{ticket} AND o.status IN (10, 20)
GROUP BY o.from_station_id, s.name
ORDER BY orderCount DESC
LIMIT 20
```
- 只需 JOIN station，不需要 province（站名已包含城市信息如"北京南"）
- `LIMIT 20` = 取前 20 名，多了柱状图放不下

**完整 XML 模板：**
```xml
<?xml version="1.0" encoding="UTF-8" ?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN"
  "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.next.dao.TrainOrderAnalyticsMapper">

  <resultMap id="AnalyticsResultMap" type="com.next.dto.OrderAnalyticsDto">
    <result column="labelKey" property="labelKey" jdbcType="VARCHAR"/>
    <result column="orderCount" property="orderCount" jdbcType="INTEGER"/>
    <result column="totalAmount" property="totalAmount" jdbcType="INTEGER"/>
  </resultMap>

  <select id="countByHour" resultMap="AnalyticsResultMap">
    -- 上面 countByHour 的 SQL
  </select>

  <select id="countByProvince" resultMap="AnalyticsResultMap">
    -- 上面 countByProvince 的 SQL
  </select>

  <select id="countByStation" resultMap="AnalyticsResultMap">
    -- 上面 countByStation 的 SQL
  </select>

</mapper>
```

---

## 第3步：OrderAnalyticsDto.java

**路径：** `common/src/main/java/com/next/dto/OrderAnalyticsDto.java`

**做什么：** 分析结果的数据传输对象，一条记录 = 一个柱子的数据

```java
package com.next.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderAnalyticsDto {
    private String labelKey;     // X轴标签：小时数 "8" / 省名 "广东" / 站名 "北京南"
    private Integer orderCount;  // Y轴高度：订票数
    private Integer totalAmount; // 可选：总金额（悬浮提示用）
}
```

- `@Data` = getter + setter + toString + equals + hashCode（Lombok 一行代替百行）
- `labelKey` 用 String：小时和省名都是字符串，站名也是

---

## 第4步：AnalyticsService.java

**路径：** `backend/src/main/java/com/next/service/AnalyticsService.java`

**做什么：** 调用 Mapper，对结果做后处理（补零、排序）

```java
package com.next.service;

import com.next.dao.TrainOrderAnalyticsMapper;
import com.next.dto.OrderAnalyticsDto;
import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import java.util.List;

@Service
public class AnalyticsService {

    @Resource
    private TrainOrderAnalyticsMapper trainOrderAnalyticsMapper;

    // 按小时统计：补全 0-23 小时中缺的时段
    public List<OrderAnalyticsDto> countByHour(String ticket) {
        List<OrderAnalyticsDto> list = trainOrderAnalyticsMapper.countByHour(ticket);
        // 补零逻辑：如果某小时没有订单，在 list 里插入 orderCount=0 的记录
        // 保证前端柱状图 X 轴 0-23 每格都有柱子
        ...
        return list;
    }

    public List<OrderAnalyticsDto> countByProvince(String ticket) {
        return trainOrderAnalyticsMapper.countByProvince(ticket);
    }

    public List<OrderAnalyticsDto> countByStation(String ticket) {
        return trainOrderAnalyticsMapper.countByStation(ticket);
    }
}
```

**补零逻辑要点：**
- 查出的 list 用 `labelKey` 建一个 Map
- 从 0 到 23 循环，Map 里没有的小时 insert 一个 `orderCount=0` 的 DTO
- 保证返回的 list 始终有 24 条记录

---

## 第5步：AnalyticsController.java

**路径：** `backend/src/main/java/com/next/controller/AnalyticsController.java`

**做什么：** 对外暴露三个 JSON 接口，返回图表数据

```java
package com.next.controller;

import com.next.common.JsonData;
import com.next.service.AnalyticsService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import javax.annotation.Resource;

@Controller
@RequestMapping("/admin/analytics")
public class AnalyticsController {

    @Resource
    private AnalyticsService analyticsService;

    // GET /admin/analytics/byHour.json?date=2026-06-12
    @RequestMapping("/byHour.json")
    @ResponseBody
    public JsonData byHour(@RequestParam String date) {
        return JsonData.success(analyticsService.countByHour(date));
    }

    // GET /admin/analytics/byProvince.json?date=2026-06-12
    @RequestMapping("/byProvince.json")
    @ResponseBody
    public JsonData byProvince(@RequestParam String date) {
        return JsonData.success(analyticsService.countByProvince(date));
    }

    // GET /admin/analytics/byStation.json?date=2026-06-12
    @RequestMapping("/byStation.json")
    @ResponseBody
    public JsonData byStation(@RequestParam String date) {
        return JsonData.success(analyticsService.countByStation(date));
    }

    // 页面入口
    @RequestMapping("/page")
    public String page() {
        return "analytics";  // 返回 WEB-INF/views/analytics.jsp
    }
}
```

- date 参数格式：`2026-06-12`（yyyy-MM-dd，和 searchLeftCount 保持一致）
- 如果 order 表的 ticket 字段是 `yyyyMMdd`，需要在 Service 里转换

---

## 第6步：analytics.jsp

**路径：** `backend/src/main/webapp/WEB-INF/views/analytics.jsp`

**做什么：** 数据分析页面，三个卡片各放一个柱状图

**页面结构：**
```
顶栏：日期选择器（date input） + 刷新按钮
一行三个卡片：
  卡片1：时段分布（柱状图，X=0~23时，Y=订票量）
  卡片2：省份排行（柱状图，X=省份，Y=订票量）
  卡片3：车站排行（柱状图，X=车站TOP20，Y=订票量）
```

**技术要点：**
1. CDN 引入 Chart.js：`<script src="https://unpkg.com/chart.js@4.4.0/dist/chart.umd.min.js"></script>`
2. 用 Vue 3 CDN 绑定数据（和现有 admin 页面一致）
3. 三个 `<canvas>` 元素，分别绑定 Chart.js 实例
4. `mounted()` 时调三个接口取数据，每个接口返回后 new Chart()

**Chart.js 初始化示例（时段柱状图）：**
```javascript
new Chart(document.getElementById('hourChart'), {
    type: 'bar',
    data: {
        labels: data.map(d => d.labelKey + '时'),   // ["0时","1时",...,"23时"]
        datasets: [{
            label: '订票量',
            data: data.map(d => d.orderCount),
            backgroundColor: '#C41E3A'               // 中国红，和项目配色一致
        }]
    },
    options: {
        responsive: true,
        plugins: {
            legend: { display: false }
        },
        scales: {
            y: { beginAtZero: true, title: { display: true, text: '订票量（张）' } },
            x: { title: { display: true, text: '时段' } }
        }
    }
});
```

---

## 第7步：admin.jsp — 加侧边栏菜单

**路径：** `backend/src/main/webapp/WEB-INF/views/admin.jsp`

**做什么：** 在左侧导航菜单加一项"数据分析"

找到侧边栏 `<ul>` 或 `<nav>` 结构，在现有菜单项（车次管理、车站管理等）后追加一行：
```html
<li><a href="/admin/analytics/page" target="content">📊 数据分析</a></li>
```

---

## 第8步：welcome.jsp — 首页卡片填真实数据

**路径：** `backend/src/main/webapp/WEB-INF/views/welcome.jsp`

**做什么：** 把四个 `"--"` 占位符换成真实统计数字

需要新增一个简单的查询接口（或在 AnalyticsController 里加 `/summary.json`）：

| 卡片 | 数据来源 | SQL |
|------|---------|-----|
| 运营车次数 | train_number | `SELECT COUNT(*) FROM train_number` |
| 可用座位数 | train_seat（分库！） | 按 status=1 COUNT（需遍历5个库） |
| 注册用户数 | train_user | `SELECT COUNT(*) FROM train_user` |
| 今日订票量 | train_order | `SELECT COUNT(*) FROM train_order WHERE ticket = ?` |

在 WelcomeController（或 AdminController）加一个 `/admin/summary.json` 接口返回这四个数字，前端 mounted 时 fetch 填入。

---

## 第9步：AgentQueryParam.java

**路径：** `frontend/src/main/java/com/next/param/AgentQueryParam.java`

**做什么：** Agent 接口的入参对象

```java
package com.next.param;

import lombok.Data;

@Data
public class AgentQueryParam {
    private String query;        // 用户输入的自然语言，如 "帮我订明天从三亚到东方最便宜的票"
    private Long userId;         // 当前用户 ID（从 Session 取）
}
```

---

## 第10步：AgentService.java

**路径：** `frontend/src/main/java/com/next/service/AgentService.java`

**做什么：** Agent 全流程：解析意图 → 查票 → 选最优 → 下单

**类结构：**

```java
@Service
@Slf4j
public class AgentService {

    @Resource private TrainStationService trainStationService;
    @Resource private TrainSeatService trainSeatService;
    @Resource private TrainCacheService trainCacheService;

    // ========== 公开入口 ==========

    // 返回给前端的结构化响应
    public Map<String, Object> processQuery(AgentQueryParam param) {
        // 1. 解析意图
        Intent intent = parseIntent(param.getQuery());
        // 2. 查票
        SearchLeftCountParam searchParam = new SearchLeftCountParam();
        searchParam.setFromStationId(intent.fromStationId);
        searchParam.setToStationId(intent.toStationId);
        searchParam.setDate(intent.date);
        List<TrainNumberLeftDto> trains = trainSeatService.searchLeftCount(searchParam);
        // 3. 筛选有票的
        trains = trains.stream().filter(t -> t.getLeftCount() > 0).collect(...);
        // 4. 选最优
        TrainNumberLeftDto best = selectBest(trains, intent.preference);
        // 5. 下单（需要乘车人 ID，默认取用户本人）
        // ...调 trainSeatService.grabTicket()
        // 6. 返回结果
        ...
    }

    // ========== 意图解析 ==========

    private Intent parseIntent(String query) {
        // 日期解析：匹配 "明天"→今天+1天, "后天"→今天+2天, "2026-06-18", "6月18号"
        // 站名解析：从 stationTree 里模糊匹配（contains）
        // 偏好解析：匹配 "最便宜"/"省钱"/"最经济" → cheapest
        //          匹配 "最快"/"最短时间" → fastest
        ...
    }

    // ========== 最优选择 ==========

    private TrainNumberLeftDto selectBest(List<TrainNumberLeftDto> trains, String preference) {
        // "cheapest" → 从 TN_ 缓存取 detailList，算各段 money 之和，比价
        // "fastest"  → 从 TN_ 缓存取 detailList，算首站 relativeMinute 和末站 relativeMinute 之差
        ...
    }

    // ========== 内部类 ==========

    @Data
    static class Intent {
        String date;           // yyyyMMdd
        Integer fromStationId;
        Integer toStationId;
        String fromName;       // 匹配到的站名（用于返回提示）
        String toName;
        String preference;     // "cheapest" / "fastest"
    }
}
```

**parseIntent 实现思路（正则匹配，不用 LLM）：**

```java
// 日期
if (query.contains("明天")) date = today.plusDays(1);
else if (query.contains("后天")) date = today.plusDays(2);
else { /* 正则匹配 yyyy-MM-dd 或 M月d号 */ }

// 站名：从 stationTree 全量列表里找 contains(query, stationName)
// 取匹配到的第一个（如果匹配多个，优先最长匹配）
List<TrainStation> allStations = trainStationService.getAll();
TrainStation fromStation = allStations.stream()
    .filter(s -> query.contains(s.getName())).findFirst().orElse(null);
TrainStation toStation = allStations.stream()
    .filter(s -> query.contains(s.getName()))
    .filter(s -> !s.getId().equals(fromStation.getId()))  // 排除已匹配的出发站
    .findFirst().orElse(null);

// 偏好
if (query.contains("便宜") || query.contains("省钱") || query.contains("经济")) preference = "cheapest";
else if (query.contains("快") || query.contains("短")) preference = "fastest";
else preference = "cheapest";  // 默认最便宜
```

**计算价格（算各段 money 之和）：**
- `trainCacheService.get("TN_" + trainNumber)` 取 JSON
- 反序列化成 `List<TrainNumberDetail>`
- 从 fromStation 走到 toStation，累加每段的 money
- `money` 字段可能是 "880/660/553" 多档价格，取最后一个（二等座）

---

## 第11步：AgentController.java

**路径：** `frontend/src/main/java/com/next/controller/AgentController.java`

**做什么：** 暴露 Agent 对话接口

```java
@Controller
@RequestMapping("/front/agent")
public class AgentController {

    @Resource
    private AgentService agentService;

    // POST /front/agent/query.json
    @RequestMapping("/query.json")
    @ResponseBody
    public JsonData query(@RequestParam String query, HttpServletRequest request) {
        AgentQueryParam param = new AgentQueryParam();
        param.setQuery(query);
        // 从 Session 取当前用户
        TrainUser user = (TrainUser) request.getSession().getAttribute("user");
        if (user == null) return JsonData.fail("请先登录");
        param.setUserId(user.getId());
        return JsonData.success(agentService.processQuery(param));
    }
}
```

---

## 第12步：index.jsp — 加 Agent 对话入口

**路径：** `frontend/src/main/webapp/WEB-INF/views/pages/index.jsp`

**做什么：** 在首页加一个 Agent 对话卡片

**位置：** 在"车次查询"面板上方或下方加一个新面板

**面板结构：**
```
┌─────────────────────────────────────┐
│ ■ AI 助手                            │
│                                     │
│  [输入框：帮我订明天从三亚到东方最便宜的票]  [发送] │
│                                     │
│  AI: 已为您找到 C7412 次列车          │
│      三亚 → 东方，二等座 ¥36           │
│      2026年6月14日 08:30 出发         │
│      ✅ 已下单，订单号 xxx-xxx         │
│      [确认支付] [取消订单]             │
└─────────────────────────────────────┘
```

**Vue 数据和方法：**
```javascript
// data
agentQuery: '',           // 用户输入
agentResult: null,        // 服务端返回结果
agentLoading: false,      // 加载态

// methods
sendAgentQuery: function() {
    if (!this.agentQuery.trim()) return;
    this.agentLoading = true;
    var formBody = 'query=' + encodeURIComponent(this.agentQuery);
    fetch('/front/agent/query.json', {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        body: formBody
    }).then(r => r.json()).then(d => {
        this.agentResult = d;
        this.agentLoading = false;
    });
}
```

---

## 代码编写顺序总结

```
第1步  ←  TrainOrderAnalyticsMapper.java      (common)    新建
第2步  ←  TrainOrderAnalyticsMapper.xml        (common)    新建
第3步  ←  OrderAnalyticsDto.java               (common)    新建
第4步  ←  AnalyticsService.java                (backend)   新建
第5步  ←  AnalyticsController.java             (backend)   新建
第6步  ←  analytics.jsp                        (backend)   新建
第7步  ←  admin.jsp（加侧边栏菜单）             (backend)   修改
第8步  ←  welcome.jsp（填真实统计数字）          (backend)   修改
                            ↑ 数据分析功能完成，可自测

第9步  ←  AgentQueryParam.java                 (frontend)  新建
第10步 ←  AgentService.java                    (frontend)  新建
第11步 ←  AgentController.java                 (frontend)  新建
第12步 ←  index.jsp（加 Agent 对话入口）        (frontend)  修改
                            ↑ Agent 功能完成，可自测
```

**自测命令：**
```bash
# 测数据分析接口
curl "http://localhost:8082/admin/analytics/byHour.json?date=2026-06-12"
curl "http://localhost:8082/admin/analytics/byProvince.json?date=2026-06-12"

# 测 Agent 接口
curl -X POST "http://localhost:8081/front/agent/query.json" \
  -d "query=帮我订明天从三亚到东方最便宜的票"

# 看数据分析页面
浏览器打开 http://localhost:8082/admin/analytics/page
```
