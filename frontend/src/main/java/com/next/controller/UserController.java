package com.next.controller;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Maps;
import com.google.common.collect.Multimap;
import com.next.common.JsonData;
import com.next.common.RequestHolder;
import com.next.dto.TrainOrderExtDto;
import com.next.model.TrainOrder;
import com.next.model.TrainOrderDetail;
import com.next.model.TrainTraveller;
import com.next.model.TrainUser;
import com.next.service.TrainOrderService;
import com.next.service.TrainStationService;
import com.next.service.TrainTravellerService;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 用户中心 Controller（User = 登录用户，Controller = HTTP 请求入口控制器）
 *
 * <p><b>类级别 @RequestMapping("/user")：</b>
 * 所有方法路径都自动加 /user 前缀。
 * 例：方法上写 "/orderList.json" → 实际路径 = /user/orderList.json</p>
 *
 * <p><b>职责：</b>
 * 负责用户端的"我的订单"页面：
 *   getTravellerList() — 获取当前用户的乘车人列表（含敏感信息脱敏）
 *   getOrderList()     — 获取当前用户的订单列表（含座位信息拼接展示）
 */
@Controller
@RequestMapping("/user")
public class UserController {

    @Resource
    private TrainOrderService trainOrderService;          // 订单 Service——查订单主表和明细表

    @Resource
    private TrainStationService trainStationService;      // 车站 Service——ID 反查车站名（如 1 → "北京南"）

    @Resource
    private TrainTravellerService trainTravellerService;  // 乘车人 Service——查当前用户绑定的乘车人

    /**
     * 获取当前用户的乘车人列表（含敏感信息脱敏）
     *
     * <p><b>调用链：</b><br>
     *   ① {@link RequestHolder#getCurrentUser()} — 从 ThreadLocal（线程本地变量）中拿出当前登录用户<br>
     *   ② trainTravellerService.getByUserId() — 两阶段查询：<br>
     *      先查 train_user_traveller（关联表）拿到乘车人 ID 列表<br>
     *      再通过 getByIdList 批量查 train_traveller（详情表）拿到完整乘车人信息
     *   ③ 对每个乘车人的身份证号做脱敏处理：保留前 3 位 + 后 3 位，中间用 **** 替换
     *   ④ 用 Builder 模式重建 TrainTraveller 对象（脱敏后的 idNumber），返回给前端
     *
     * <p><b>身份证脱敏规则（hideSensitiveMsg）：</b><br>
     *   "320102199001011234" → "320****234"<br>
     *   只保留前 3 位和后 3 位，中间用 4 个星号填充<br>
     *   如果长度不足 7 位（异常数据），直接原样返回不处理
     *
     * <p><b>RequestHolder 是什么？</b><br>
     *   处理请求时，LoginInterceptor（登录拦截器）把 Session 里的用户对象
     *   放入 ThreadLocal。Controller 层通过 RequestHolder.getCurrentUser()
     *   拿到当前请求对应的用户，不用每个方法都传 HttpServletRequest 参数。
     *   ThreadLocal = 线程级隔离的存储空间，每个线程只能看到自己的数据，
     *   天然线程安全，不会串用户。
     *
     * @return  JsonData.success(脱敏后的乘车人列表)
     */
    @RequestMapping("/travellerList.json")
    @ResponseBody
    public JsonData getTravellerList() {
        TrainUser trainUser = RequestHolder.getCurrentUser();                          // 从 ThreadLocal 取当前用户
        List<TrainTraveller> trainTravellerList = trainTravellerService.getByUserId(trainUser.getId()); // 查关联表 + 详情表
        List<TrainTraveller> showList = trainTravellerList.stream().map(               // stream = 流式处理
                trainTraveller -> TrainTraveller.builder()
                        .id(trainTraveller.getId())
                        .name(trainTraveller.getName())
                        .idNumber(hideSensitiveMsg(trainTraveller.getIdNumber()))      // 脱敏后的身份证号
                        .adultFlag(trainTraveller.getAdultFlag())
                        .build())
                .collect(Collectors.toList());                                         // 收集回 List
        return JsonData.success(showList);
    }

    /**
     * 添加乘车人（Add = 新增，Traveller = 乘车人）
     *
     * 一个用户可以绑定多个乘车人（自己+家人+同事），下单时为每个乘车人单独占座。
     * 实名认证后的用户才能添加乘车人。
     */
    @RequestMapping("/addTraveller.json")
    @ResponseBody
    public JsonData addTraveller(
            @RequestParam String name,
            @RequestParam String idNumber,
            @RequestParam(defaultValue = "1") Byte adultFlag) {

        TrainUser trainUser = RequestHolder.getCurrentUser();
        if (trainUser.getVerifyStatus() == null || trainUser.getVerifyStatus() != 1) {
            return JsonData.fail("请先完成实名认证");
        }

        TrainTraveller traveller = TrainTraveller.builder()
                .name(name)
                .idNumber(idNumber)
                .adultFlag(adultFlag)
                .sex((byte) 0)
                .idType((short) 1)
                .build();
        trainTravellerService.save(traveller, trainUser.getId());
        return JsonData.success(traveller);
    }

    /**
     * 敏感信息脱敏（Hide = 隐藏，Sensitive = 敏感的，Msg = Message = 信息串）
     *
     * <p>对于身份证号这类高敏感信息，前端展示时不能显示完整的。
     * 脱敏规则：保留前 3 位 + "****" + 保留后 3 位。
     * 长度不足 7 位的字符串不做脱敏（可能是空串或异常数据）。</p>
     *
     * @param msg  原始字符串（如 "320102199001011234"）
     * @return     脱敏后字符串（如 "320****234"）
     */
    private String hideSensitiveMsg(String msg) {
        if (StringUtils.isBlank(msg) || msg.length() < 7) {
            return msg;   // 空串或太短 → 不处理，原样返回
        }
        return msg.substring(0, 3)                                   // 前 3 位（省份 + 城市 + 区县代码）
                + "****"                                              // 中间替换为 4 个星号
                + msg.substring(msg.length() - 3);                    // 后 3 位
    }

    /**
     * 获取当前用户的订单列表 —— "我的订单"页面核心接口
     *
     * <p><b>整体流程（四步拼数据）：</b>
     *   ① 查当前用户的所有订单（主表 train_order）
     *   ② 查当前用户的所有乘车人 → 建 nameMap（ID → 姓名），用于座位信息展示
     *   ③ 查订单的所有明细（明细表 train_order_detail）→ 建 Multimap（订单ID → 明细列表），组装座位信息
     *   ④ 把以上数据拼成 TrainOrderExtDto 列表返回前端
     *
     * <p><b>为什么用 Multimap（一对多 Map）？</b><br>
     *   一个订单可能有多张票（多个乘车人），即 orderId → List&lt;TrainOrderDetail&gt;
     *   普通 Map 要这样写：Map&lt;String, List&lt;TrainOrderDetail&gt;&gt;，put 的时候还要判空和 new List。
     *   Guava Multimap 一行搞定：multimap.put(orderId, detail)，
     *   同一个 key 多次 put 的值自动收集到一个 Collection 里。</p>
     *
     * <p><b>时间转换链路：</b><br>
     *   Date（order.getTrainStart()）→ .toInstant()（转 Instant 时间戳）<br>
     *   → .atZone(zoneId)（加系统默认时区）→ .toLocalDateTime()（转本地日期时间）<br>
     *   → 用 DateTimeFormatter 格式化为 "MM-dd HH:mm" 展示</p>
     *
     * <p><b>status = 10 / 20 的含义：</b><br>
     *   10 = 未支付（可显示"去支付"按钮 = showPay）<br>
     *   20 = 已支付（可显示"取消订单"按钮 = showCancel）<br>
     *   其他状态（如 30=已取消, 40=已退款）两个按钮都隐藏</p>
     *
     * @return  JsonData.success( List&lt;TrainOrderExtDto&gt; )，订单为空时返回空 data
     */
    @RequestMapping("/getOrderList.json")
    @ResponseBody
    public JsonData getOrderList() {
        // ── ① 查当前用户的所有订单 ──
        TrainUser trainUser = RequestHolder.getCurrentUser();                          // ThreadLocal 取当前用户
        List<TrainOrder> orderList = trainOrderService.getOrderList(trainUser.getId()); // 查 train_order 表
        if (CollectionUtils.isEmpty(orderList)) {
            return JsonData.success();                                                 // 没订单直接返回空
        }

        // ── ② 查乘车人 → 建 nameMap（ID → 姓名），用于后面拼接座位信息 ──
        List<TrainTraveller> trainTravellerList = trainTravellerService.getByUserId(trainUser.getId());
        Map<Long, String> travellerNameMap = Maps.newHashMap();                        // HashMap：乘车人 ID → 姓名
        trainTravellerList.parallelStream().forEach(trainTraveller ->
                travellerNameMap.put(trainTraveller.getId(), trainTraveller.getName()));

        // ── ③ 查订单明细 → 建 orderDetailMultimap（订单ID → 该订单下的所有票） ──
        List<String> orderIdList = orderList.stream()
                .map(order -> order.getOrderId())                                     // 提取所有订单 ID
                .collect(Collectors.toList());
        List<TrainOrderDetail> orderDetailList = trainOrderService.getOrderDetailList(orderIdList); // 批量查明细
        // HashMultimap = Key → Collection<V>，同一个 key 多次 put 自动追加，不用判空 new List
        Multimap<String, TrainOrderDetail> orderDetailMultimap = HashMultimap.create();
        orderDetailList.parallelStream().forEach(trainOrderDetail ->
                orderDetailMultimap.put(trainOrderDetail.getParentOrderId(), trainOrderDetail));

        // ── ④ 拼装 DTO 列表 ──
        DateTimeFormatter df = DateTimeFormatter.ofPattern("MM-dd HH:mm");             // 日期格式器（线程安全）
        ZoneId zoneId = ZoneId.systemDefault();                                        // 系统默认时区

        List<TrainOrderExtDto> dtoList = orderList.stream().map(order -> {
            TrainOrderExtDto dto = new TrainOrderExtDto();
            dto.setTrainOrder(order);                                                  // 主订单所有字段
            dto.setFromStationName(trainStationService.getStationNameById(order.getFromStationId())); // 出发站名
            dto.setToStationName(trainStationService.getStationNameById(order.getToStationId()));     // 到达站名
            dto.setShowPay(order.getStatus() == 10);                                   // 10=未支付→可支付
            dto.setShowCancel(order.getStatus() == 20);                                // 20=已支付→可取消

            // 时间转换：java.util.Date → Instant → ZonedDateTime → LocalDateTime → 格式化字符串
            LocalDateTime startTime = order.getTrainStart().toInstant().atZone(zoneId).toLocalDateTime();
            LocalDateTime endTime = order.getTrainEnd().toInstant().atZone(zoneId).toLocalDateTime();
            // 取该订单下的所有明细（多张票）
            Collection<TrainOrderDetail> tmpOrderDetailList = orderDetailMultimap.get(order.getOrderId());
            // 拼成座位展示字符串：如 "06-15 08:30~06-15 12:00 张三 3车5排A座; 李四 3车5排B座 (金额：500元）"
            dto.setSeatInfo(startTime.format(df) + "~" + endTime.format(df) + " "
                    + generateSeatInfo(tmpOrderDetailList, travellerNameMap) + " "
                    + "(金额：" + order.getTotalMoney() + "元）");
            return dto;
        }).collect(Collectors.toList());

        return JsonData.success(dtoList);
    }

    /**
     * 生成座位信息展示字符串（Generate = 生成，Seat = 座位，Info = 信息）
     *
     * <p>把一条订单下的多张票明细拼成前端展示用的字符串：
     * "张三 3车5排A座; 李四 3车5排B座"</p>
     *
     * <p>StringBuilder(tmpOrderDetailList.size() * 20)：
     * 预估字符串长度（每条明细约 20 个字符），提前分配容量避免 StringBuilder 反复扩容。</p>
     *
     * @param tmpOrderDetailList  某订单下的所有票明细
     * @param travellerNameMap    乘车人 ID → 姓名映射
     * @return                    拼接好的座位展示字符串，如 "张三 3车5排A座; 李四 4车1排C座"
     */
    /**
     * 导出当前用户的订单为 CSV 文件（Export = 导出，CSV = 逗号分隔值文件）
     *
     * <p>Content-Type 设为 text/csv；charset=UTF-8，前端可用 &lt;a download&gt; 或
     * window.open 触发浏览器下载。BOM 头保证 Excel 正确识别中文。</p>
     */
    @RequestMapping("/exportOrders.csv")
    @ResponseBody
    public void exportOrdersCsv(HttpServletResponse response) throws IOException {
        TrainUser trainUser = RequestHolder.getCurrentUser();
        List<TrainOrder> orderList = trainOrderService.getOrderList(trainUser.getId());

        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment;filename=orders.csv");

        PrintWriter writer = response.getWriter();
        // BOM for Excel UTF-8
        writer.write('﻿');
        writer.println("订单号,车次,日期,出发站,到达站,发车时间,到达时间,金额(元),状态");

        DateTimeFormatter df = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        ZoneId zoneId = ZoneId.systemDefault();

        for (TrainOrder order : orderList) {
            if (order == null) continue;
            String fromStation = trainStationService.getStationNameById(order.getFromStationId());
            String toStation = trainStationService.getStationNameById(order.getToStationId());
            String startTime = order.getTrainStart().toInstant().atZone(zoneId).toLocalDateTime().format(df);
            String endTime = order.getTrainEnd().toInstant().atZone(zoneId).toLocalDateTime().format(df);
            String statusText;
            switch (order.getStatus()) {
                case 10: statusText = "待支付"; break;
                case 20: statusText = "已支付"; break;
                case 30: statusText = "已取消"; break;
                case 40: statusText = "已退款"; break;
                default: statusText = "未知";
            }

            writer.print(order.getOrderId());
            writer.print(',');
            writer.print(escapeCsv(order.getTrainNumberId()));
            writer.print(',');
            writer.print(escapeCsv(order.getTicket()));
            writer.print(',');
            writer.print(escapeCsv(fromStation));
            writer.print(',');
            writer.print(escapeCsv(toStation));
            writer.print(',');
            writer.print(escapeCsv(startTime));
            writer.print(',');
            writer.print(escapeCsv(endTime));
            writer.print(',');
            writer.print(order.getTotalMoney());
            writer.print(',');
            writer.println(escapeCsv(statusText));
        }
        writer.flush();
    }

    /**
     * CSV 字段转义——字段中含逗号、引号或换行时，用双引号包裹
     */
    private String escapeCsv(Object value) {
        if (value == null) return "";
        String s = value.toString();
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    private String generateSeatInfo(Collection<TrainOrderDetail> tmpOrderDetailList,
                                    Map<Long, String> travellerNameMap) {
        if (CollectionUtils.isEmpty(tmpOrderDetailList)) {
            return "";
        }
        int index = 0;
        // 预估容量：每条 ~20 字符，new StringBuilder(capacity) 避免多次扩容
        StringBuilder stringBuilder = new StringBuilder(tmpOrderDetailList.size() * 20);
        for (TrainOrderDetail trainOrderDetail : tmpOrderDetailList) {
            // 跳过异常数据：乘车人 ID=0（系统占位）或 nameMap 里没有此人
            if (trainOrderDetail.getTravellerId() == 0
                    || !travellerNameMap.containsKey(trainOrderDetail.getTravellerId())) {
                continue;
            }
            if (index > 0) {
                stringBuilder.append("; ");                                            // 多张票用分号隔开
            }
            stringBuilder.append(travellerNameMap.get(trainOrderDetail.getTravellerId())) // 乘车人姓名
                    .append(" ")
                    .append(trainOrderDetail.getCarriageNumber()).append("车")          // 车厢号
                    .append(trainOrderDetail.getRowNumber()).append("排")               // 排号
                    .append(trainOrderDetail.getSeatNumber()).append("座");             // 座位号
            index++;
        }
        return stringBuilder.toString();                                               // 返回最终拼接字符串
    }
   
}
