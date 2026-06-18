package com.next.service;

import com.next.common.RequestHolder;
import com.next.model.TrainOrder;
import com.next.model.TrainStation;
import com.next.model.TrainTraveller;
import com.next.model.TrainUser;
import com.next.param.CancelOrderParam;
import com.next.param.GrabTicketParam;
import com.next.param.SearchLeftCountParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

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

    private Integer findStationId(String name) {
        List<TrainStation> all = trainStationService.getAll();
        for (TrainStation s : all) {
            if (s.getName().contains(name) || name.contains(s.getName())) {
                return s.getId();
            }
        }
        return null;
    }

    public String searchTrains(String fromStation, String toStation, String date) {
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
            return "未找到从 " + fromStation + " 到 " + toStation + "(" + date + "）的车次，请尝试其他日期。";
        }
        return "找到 " + list.size() + " 趟车次，以下为搜索结果：\n" + list.toString();
    }

    public String bookTicket(String fromStation, String toStation, String date, String trainNumber) {
        TrainUser user = RequestHolder.getCurrentUser();
        if(user.getVerifyStatus() == null || user.getVerifyStatus() != 1)
        return "您还未通过实名认证，请先完成实名认证后再下单。";
        
        if (user == null) {
            return "您尚未登录，请先登录后再下单。";
        }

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
            return "下单成功！乘车人：" + traveller.getName() + "，车次：" + trainNumber
                + "，行程：" + fromStation + "→" + toStation + "，日期：" + date
                + "\n订单详情：" + result.toString()
                + "\n请在30分钟内完成支付，否则订单将自动取消。";
        } catch (Exception e) {
            return "下单失败：" + e.getMessage();
        }
    }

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

    public String cancelTicket(String orderId) {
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
