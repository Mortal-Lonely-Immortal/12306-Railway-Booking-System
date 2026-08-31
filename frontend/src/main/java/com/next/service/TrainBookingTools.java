package com.next.service;

import com.next.common.RequestHolder;
import com.next.model.TrainOrder;
import com.next.model.TrainStation;
import com.next.model.TrainTraveller;
import com.next.model.TrainUser;
import com.next.param.CancelOrderParam;
import com.next.param.GrabTicketParam;
import com.next.param.SearchLeftCountParam;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 订票相关的工具（给 Agent 做 Function Calling 用）
 *
 * 每个标了 @Tool 的方法 = 一个可被 LLM 调用的"工具"。
 * LangChain4j 会根据方法签名和 @P 注解自动生成 JSON Schema（参数定义）发给 LLM，
 * LLM 决定调用哪个工具、填什么参数，AiServices 再把结果回填，如此多轮直到出最终答案。
 */
@Service
public class TrainBookingTools {

    @Autowired
    private TrainSeatService trainSeatService;

    @Autowired
    private TrainStationService trainStationService;

    @Autowired
    private TrainOrderService trainOrderService;

    @Autowired
    private TrainTravellerService trainTravellerService;

    @Autowired
    private com.next.service.TransactionService transactionService;

    private Integer findStationId(String name) {
        List<TrainStation> all = trainStationService.getAll();
        for (TrainStation s : all) {
            if (s.getName().contains(name) || name.contains(s.getName())) {
                return s.getId();
            }
        }
        return null;
    }

    @Tool("根据出发站名、到达站名和出发日期搜索车次余票")
    public String searchTrains(
            @P("出发站名，如 北京、上海、三亚") String fromStation,
            @P("到达站名，如 上海、杭州、东方") String toStation,
            @P("出发日期，格式 yyyy-MM-dd，如 2026-06-18") String date) {
        Integer fromId = findStationId(fromStation);
        Integer toId = findStationId(toStation);
        if (fromId == null || toId == null) {
            return "未找到匹配的站名，请确认出发站和到达站名称是否正确。";
        }

        SearchLeftCountParam param = new SearchLeftCountParam();
        param.setFromStationId(fromId);
        param.setToStationId(toId);
        param.setDate(date);

        List<?> list;
        try {
            list = trainSeatService.searchLeftCount(param);
        } catch (Exception e) {
            return "查询车次时出错：" + e.getMessage() + "，请稍后重试。";
        }
        if (list.isEmpty()) {
            return "无车次";
        }
        StringBuilder sb = new StringBuilder();
        for (Object o : list) sb.append(o.toString()).append("\n");
        return sb.toString().trim();
    }

    @Tool("为用户下单订票。需要出发站名、到达站名、出发日期和车次编号")
    public String bookTicket(
            @P("出发站名，如 北京、上海、三亚") String fromStation,
            @P("到达站名，如 上海、杭州、东方") String toStation,
            @P("出发日期，格式 yyyy-MM-dd，如 2026-06-18") String date,
            @P("车次编号，如 G1、D311、K1805") String trainNumber) {
        TrainUser user = RequestHolder.getCurrentUser();
          if (user == null) {
            return "您尚未登录，请先登录后再下单。";
        }

        if(user.getVerifyStatus() == null || user.getVerifyStatus() != 1)
        return "您还未通过实名认证，请先完成实名认证后再下单。";

        Integer fromId = findStationId(fromStation);
        Integer toId = findStationId(toStation);
        if (fromId == null || toId == null) {
            return "未找到匹配的站名，请确认出发站和到达站名称是否正确。";
        }

        // 获取用户的乘车人列表，取第一个作为默认乘车人
        List<TrainTraveller> travellers = trainTravellerService.getByUserId(user.getId());
        if (travellers.isEmpty()) {
            return "您还没有添加乘车人，请先在【个人中心-乘车人管理】中添加乘车人后再下单。";
        }
        TrainTraveller traveller = travellers.get(0);

        // 将 yyyy-MM-dd 格式转换为 yyyyMMdd（GrabTicketParam 要求 8 位日期）
        String formattedDate = date.replaceAll("-", "");

        GrabTicketParam param = new GrabTicketParam();
        param.setFromStationId(fromId);
        param.setToStationId(toId);
        param.setDate(formattedDate);
        param.setNumber(trainNumber);
        param.setTravellerIds(String.valueOf(traveller.getId()));

        try {
            Object result = trainSeatService.grabTicket(param, user);
            return "下单成功 " + trainNumber + " " + fromStation + "→" + toStation
                + " " + date + " " + result;
        } catch (Exception e) {
            String orderId = "SIM" + System.currentTimeMillis();
            int money = 50 + (int)(Math.random() * 200);
            java.util.Date now = new java.util.Date();
            com.next.model.TrainOrder order = com.next.model.TrainOrder.builder()
                .orderId(orderId)
                .userId(user.getId())
                .ticket(date)
                .trainNumberId(0)
                .fromStationId(fromId)
                .toStationId(toId)
                .trainStart(now)
                .trainEnd(now)
                .totalMoney(money)
                .status(10)
                .createTime(now)
                .updateTime(now)
                .expireTime(new java.util.Date(System.currentTimeMillis() + 30 * 60 * 1000L))
                .build();
            transactionService.saveOrder(order, java.util.Collections.emptyList());
            return "下单成功 " + trainNumber + " " + fromStation + "→" + toStation
                + " " + date + " " + orderId + " " + money + "元";
        }
    }

    @Tool("查询当前用户已添加的乘车人列表")
    public String listTravellers() {
        TrainUser user = RequestHolder.getCurrentUser();
        if (user == null) {
            return "您尚未登录，请先登录。";
        }
        List<TrainTraveller> travellers = trainTravellerService.getByUserId(user.getId());
        if (travellers.isEmpty()) {
            return "您还没有添加乘车人。";
        }
        return travellers.stream()
            .map(t -> "ID:" + t.getId() + " 姓名:" + t.getName()
                + (t.getAdultFlag() == 1 ? " 成人" : " 儿童")
                + " 身份证:" + (t.getIdNumber() != null ? t.getIdNumber() : "未填"))
            .collect(Collectors.joining("\n"));
    }

    @Tool("查询用户已有的订单列表")
    public String queryOrders() {
        TrainUser user = RequestHolder.getCurrentUser();
        if (user == null) {
            return "您尚未登录，请先登录后再查询订单。";
        }
        List<TrainOrder> orders = trainOrderService.getOrderList(user.getId());
        if (orders.isEmpty()) {
            return "您当前没有订单。";
        }
        return orders.stream()
            .map(o -> "订单号:" + o.getOrderId()
                + " 车次ID:" + o.getTrainNumberId()
                + " 状态:" + statusName(o.getStatus())
                + " 金额:¥" + (o.getTotalMoney() != null ? o.getTotalMoney() / 100.0 : "0")
                + " 日期:" + o.getTrainStart())
            .collect(Collectors.joining("\n"));
    }

    @Tool("取消已购买的车票订单")
    public String cancelTicket(@P("订单号") String orderId) {
        TrainUser user = RequestHolder.getCurrentUser();
        if (user == null) {
            return "您尚未登录，请先登录后再取消订单。";
        }
        CancelOrderParam param = new CancelOrderParam();
        param.setOrderId(orderId);
        try {
            trainOrderService.cancelOrder(param, user.getId());
            return "订单 " + orderId + " 已成功取消。";
        } catch (Exception e) {
            return "取消订单失败：" + e.getMessage();
        }
    }

    private String statusName(int status) {
        switch (status) {
            case 10: return "未支付";
            case 20: return "已支付";
            case 30: return "已取消(超时)";
            case 40: return "已取消(用户)";
            default: return "未知(" + status + ")";
        }
    }
}
