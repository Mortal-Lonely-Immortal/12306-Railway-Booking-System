package com.next.dao;

import org.apache.ibatis.annotations.Param;
import java.util.List;
import java.util.Map;

public interface AnalyticsMapper {

    /** 统计卡片：总车次数 */
    Integer countTrains();

    /** 统计卡片：今日营收（已支付订单金额） */
    Integer todayRevenue(@Param("ticket") String ticket);

    /** 统计卡片：注册用户数 */
    Integer countUsers();

    /** 统计卡片：今日出票数 */
    Integer countTodayOrders(@Param("ticket") String ticket);

    /** 按小时统计订单（柱状图） */
    List<Map<String, Object>> ordersByHour(@Param("ticket") String ticket);

    /** 按状态统计订单（饼图） */
    List<Map<String, Object>> ordersByStatus(@Param("ticket") String ticket);

    /** 按出发站统计订单 TOP10（柱状图） */
    List<Map<String, Object>> ordersByStation(@Param("ticket") String ticket);

    /** 按省份+车站统计当日订单（中国地图热力图） */
    List<Map<String, Object>> ordersByProvinceStation(@Param("ticket") String ticket);
}
