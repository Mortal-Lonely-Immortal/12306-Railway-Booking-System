package com.next.service;

import com.next.dao.AnalyticsMapper;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据分析服务（Analytics = 数据分析，Service = 服务层）
 *
 * 负责管理端仪表盘的数据聚合与加工，处于 Controller → Service → Mapper 三层中的中间层。
 * 向上给 AnalyticsController 提供 JSON 就绪数据，向下调用 AnalyticsMapper 执行 SQL 查询。
 *
 * 数据加工职责：
 *   1. 按小时统计 — SQL 只返回有订单的小时，Service 负责补全 0~23 共 24 个点
 *   2. 按状态统计 — SQL 返回数字状态码，Service 负责映射为中文名称（10→"未支付"）
 *   3. 概览卡片 — 一次调用返回 4 个指标，前端一个请求拿到全部卡片数据
 */
@Service                       // @Service：声明为 Spring 服务层 Bean，启动时扫描并注册到容器
public class AnalyticsService {

    @Resource                   // @Resource：Java 标准注入注解，按名称匹配 Bean 并自动赋值
    private AnalyticsMapper analyticsMapper;   // analyticsMapper（分析映射器）：负责发 SQL 查订单统计数据

    // ==================== 状态码 → 中文名映射表 ====================
    // LinkedHashMap 保证遍历顺序 = 插入顺序，饼图展示时未支付→已支付→超时→取消 依次排列

    private static final Map<Integer, String> STATUS_NAMES = new LinkedHashMap<>();
    static {
        STATUS_NAMES.put(10, "未支付");       // 10 = 刚下单，还未付款
        STATUS_NAMES.put(20, "已支付");       // 20 = 支付成功，待出行
        STATUS_NAMES.put(30, "超时取消");     // 30 = 30 分钟未支付，RabbitMQ 死信队列自动取消
        STATUS_NAMES.put(40, "用户取消");     // 40 = 用户主动点击取消订单
    }

    // ==================== 仪表盘概览卡片 ====================

    /**
     * 仪表盘顶部 4 张统计卡片的数据（概览 = overview，即总览/一览）
     *
     * @param ticket 日期，格式 yyyyMMdd（如 "20260618"），DB 中订单按此格式分天存储
     * @return 有序 Map，4 个 key：totalTrains / totalUsers / todayOrders / todayRevenue
     */
    public Map<String, Object> getOverview(String ticket) {
        Map<String, Object> overview = new LinkedHashMap<>();  // LinkedHashMap = 保持插入顺序的 HashMap
        overview.put("totalTrains", analyticsMapper.countTrains());        // countTrains = 统计车次总数（全表 COUNT）
        overview.put("totalUsers", analyticsMapper.countUsers());          // countUsers = 统计注册用户总数
        overview.put("todayOrders", analyticsMapper.countTodayOrders(ticket)); // countTodayOrders = 当天订单数（WHERE ticket = 日期）
        overview.put("todayRevenue", analyticsMapper.todayRevenue(ticket));   // todayRevenue = 当天已支付订单总金额（分）
        return overview;
    }

    // ==================== 按小时统计（柱状图数据源） ====================

    /**
     * 按小时统计当天订单量，用于柱状图 X 轴 = 0:00~23:00，Y 轴 = 订单数
     *
     * 为什么需要补全？
     *   SQL 的 GROUP BY HOUR(create_time) 只返回有订单的小时（如 8,9,10,14,15），
     *   但前端柱状图需要 24 个柱子等宽排列——如果只给 5 个点，柱子会挤在一起。
     *   所以 Service 先初始化 24 个 0，再用 SQL 结果覆盖有值的格子。
     *
     * @param ticket 日期 yyyyMMdd
     * @return 长度为 24 的列表，每个元素 {hour: 0~23, cnt: 订单数}
     */
    public List<Map<String, Object>> getOrdersByHour(String ticket) {
        List<Map<String, Object>> raw = analyticsMapper.ordersByHour(ticket);  // raw = 原始数据，只含非零小时

        // 步骤 1：初始化 24 个格子全为 0
        Map<Integer, Long> hourMap = new LinkedHashMap<>();  // LinkedHashMap 保证 0→1→2→...→23 顺序
        for (int i = 0; i < 24; i++) {
            hourMap.put(i, 0L);                              // 0L = long 类型的 0，因为 cnt 可能是大数字
        }

        // 步骤 2：用 SQL 返回的非零数据覆盖对应小时
        for (Map<String, Object> row : raw) {
            Object h = row.get("hour");                      // MyBatis resultType=HashMap 返回的 hour 列
            Object c = row.get("cnt");                       // MyBatis 返回的 cnt 列（COUNT(*) 的结果）
            // MySQL HOUR() 函数返回 Integer，但 MyBatis HashMap 可能转成不同 Number 子类
            int hour = h instanceof Number ? ((Number) h).intValue() : Integer.parseInt(h.toString());
            long cnt = c instanceof Number ? ((Number) c).longValue() : Long.parseLong(c.toString());
            hourMap.put(hour, cnt);                          // 覆盖默认的 0
        }

        // 步骤 3：从有序 Map 转为 List<Map>，前端用 JSON 数组接收
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<Integer, Long> e : hourMap.entrySet()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("hour", e.getKey());                       // 小时 0~23
            m.put("cnt", e.getValue());                      // 该小时订单数
            result.add(m);
        }
        return result;
    }

    // ==================== 按状态统计（饼图数据源） ====================

    /**
     * 按订单状态统计当天订单占比，用于饼图展示（未支付 / 已支付 / 超时取消 / 用户取消）
     *
     * 数据转换：DB 存的是数字状态码（10/20/30/40），前端饼图需要中文标签，
     * 所以 Service 查 STATUS_NAMES 映射表把数字翻成中文。
     *
     * @param ticket 日期 yyyyMMdd
     * @return 列表，每个元素 {name: "已支付", cnt: 15}
     */
    public List<Map<String, Object>> getOrdersByStatus(String ticket) {
        List<Map<String, Object>> raw = analyticsMapper.ordersByStatus(ticket);  // raw = 原始数据，status 是数字
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : raw) {
            Object s = row.get("status");                    // MyBatis HashMap 返回的 status 列
            int status = s instanceof Number ? ((Number) s).intValue() : Integer.parseInt(s.toString());
            // 查映射表：10→"未支付" 20→"已支付" 30→"超时取消" 40→"用户取消"，未知码兜底显示"状态XX"
            String name = STATUS_NAMES.getOrDefault(status, "状态" + status);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", name);                             // 中文状态名，饼图扇区标签
            m.put("cnt", row.get("cnt"));                    // 该状态的订单数量，饼图扇区大小
            result.add(m);
        }
        return result;
    }

    // ==================== 按出发站统计 TOP10（横向柱状图数据源） ====================

    /**
     * 按出发站统计当天订单量 TOP10，用于横向柱状图展示热门出发站排名
     *
     * SQL 层已做 JOIN + ORDER BY + LIMIT 10，Service 无需额外加工，直接透传。
     *
     * @param ticket 日期 yyyyMMdd
     * @return 最多 10 条，每条 {station: "三亚", cnt: 42}，按 cnt 降序
     */
    public List<Map<String, Object>> getOrdersByStation(String ticket) {
        return analyticsMapper.ordersByStation(ticket);      // 直接透传，SQL 已做 TOP10 排序和截断
    }

    // ==================== 省份拥堵图（中国地图热力图数据源） ====================

    // 拥堵等级阈值：按订单数分三档，≤正常上限=正常，≤繁忙上限=繁忙，>繁忙上限=爆满
    private static final int CONGEST_NORMAL = 0;   // 正常（绿色）
    private static final int CONGEST_BUSY = 1;     // 繁忙（黄色）
    private static final int CONGEST_FULL = 2;     // 爆满（红色）

    // Primer CSS 警告色 — 对应三个拥堵等级
    private static final String COLOR_NORMAL = "#22863a";   // 成功绿：运力充足
    private static final String COLOR_BUSY   = "#b08800";   // 警告黄：接近饱和
    private static final String COLOR_FULL   = "#cb2431";   // 危险红：已经爆满

    /**
     * 按省份聚合当日订单量，计算拥堵等级，用于中国地图着色
     *
     * 计算逻辑：
     *   1. SQL 返回每站订单数（按省份+车站分组）
     *   2. 省内各站求和→省份总订单量
     *   3. 按省份订单量排序，前 20% 标记为爆满（红），20%~50% 标记为繁忙（黄），其余正常（绿）
     *   4. 同时返回省内 TOP3 热门站的拥堵详情
     *
     * @param ticket 日期 yyyyMMdd
     * @return [{province, shortName, level(0/1/2), color, totalOrders, topStations: [{station, cnt, level}]}]
     */
    public List<Map<String, Object>> getProvinceCongestion(String ticket) {
        List<Map<String, Object>> raw = analyticsMapper.ordersByProvinceStation(ticket);

        // 步骤 1：按省份聚合 → provinceMap: { "海南": {totalOrders: 150, stations: [...]} }
        Map<String, Map<String, Object>> provinceMap = new LinkedHashMap<>();
        for (Map<String, Object> row : raw) {
            String province = (String) row.get("province");
            String shortName = (String) row.get("shortName");
            String station = (String) row.get("station");
            Object c = row.get("cnt");
            long cnt = c instanceof Number ? ((Number) c).longValue() : Long.parseLong(c.toString());

            provinceMap.computeIfAbsent(province, k -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("province", province);
                m.put("shortName", shortName != null ? shortName : province);
                m.put("totalOrders", 0L);
                m.put("stations", new ArrayList<Map<String, Object>>());
                return m;
            });

            @SuppressWarnings("unchecked")
            Map<String, Object> pm = provinceMap.get(province);
            pm.put("totalOrders", (Long) pm.get("totalOrders") + cnt);

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> stations = (List<Map<String, Object>>) pm.get("stations");
            Map<String, Object> sm = new LinkedHashMap<>();
            sm.put("station", station);
            sm.put("cnt", cnt);
            stations.add(sm);
        }

        if (provinceMap.isEmpty()) {
            return new ArrayList<>();
        }

        // 步骤 2：按总订单量排序，取最大值用于阈值计算
        List<Map.Entry<String, Map<String, Object>>> sorted = new ArrayList<>(provinceMap.entrySet());
        sorted.sort((a, b) -> Long.compare(
            (Long) b.getValue().get("totalOrders"),
            (Long) a.getValue().get("totalOrders")));

        long maxOrders = (Long) sorted.get(0).getValue().get("totalOrders");
        if (maxOrders == 0) maxOrders = 1;  // 避免除零

        // 步骤 3：分配拥堵等级 — 按相对值：>80%最大=爆满，>40%=繁忙，≤40%=正常
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, Map<String, Object>> e : sorted) {
            Map<String, Object> pm = e.getValue();
            long total = (Long) pm.get("totalOrders");
            double ratio = (double) total / maxOrders;

            int level;
            String color;
            if (ratio > 0.8) {
                level = CONGEST_FULL;
                color = COLOR_FULL;
            } else if (ratio > 0.4) {
                level = CONGEST_BUSY;
                color = COLOR_BUSY;
            } else {
                level = CONGEST_NORMAL;
                color = COLOR_NORMAL;
            }

            pm.put("level", level);
            pm.put("color", color);

            // 步骤 4：省内 TOP3 热门站
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> stations = (List<Map<String, Object>>) pm.get("stations");
            stations.sort((a, b) -> Long.compare(
                (Long) b.get("cnt"), (Long) a.get("cnt")));
            List<Map<String, Object>> top3 = new ArrayList<>();
            for (int i = 0; i < Math.min(3, stations.size()); i++) {
                Map<String, Object> s = stations.get(i);
                Map<String, Object> sm = new LinkedHashMap<>();
                sm.put("station", s.get("station"));
                sm.put("cnt", s.get("cnt"));
                double sRatio = maxOrders > 0 ? (Long) s.get("cnt") / (double) maxOrders : 0;
                if (sRatio > 0.8) {
                    sm.put("level", CONGEST_FULL);
                } else if (sRatio > 0.4) {
                    sm.put("level", CONGEST_BUSY);
                } else {
                    sm.put("level", CONGEST_NORMAL);
                }
                top3.add(sm);
            }
            pm.put("topStations", top3);
            pm.remove("stations");  // 不传输全量站列表，只传 top3
            pm.remove("totalOrders"); // totalOrders 仅用于后端计算，前端不需要

            result.add(pm);
        }
        return result;
    }
}
