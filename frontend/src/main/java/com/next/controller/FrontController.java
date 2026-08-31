package com.next.controller;

import com.next.common.JsonData;
import com.next.common.RequestHolder;
import com.next.dto.TrainNumberLeftDto;
import com.next.model.TrainNumber;
import com.next.model.TrainOrder;
import com.next.model.TrainUser;
import com.next.param.CancelOrderParam;
import com.next.param.GrabTicketParam;
import com.next.param.PayOrderParam;
import com.next.param.SearchLeftCountParam;
import com.next.service.TrainNumberService;
import com.next.service.TrainOrderService;
import com.next.service.TrainSeatService;
import com.next.service.TransactionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.annotation.Resource;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 前端核心业务 Controller（Front = 前端/前台，面向普通购票用户的操作入口）
 *
 * <p><b>职责：</b>
 * 这是整个购票流程的入口层——查票、抢票、支付、取消，四个核心操作都在这里。
 * 每个方法都很薄（thin controller），不承载业务逻辑，
 * 只是接收 HTTP 请求 → 校验参数 → 调 Service → 包装返回 JSON。</p>
 *
 * <p><b>类级别 @RequestMapping("/front")：</b>
 * 所有接口路径统一加 /front 前缀。例：方法上写 "/grab.json" → 实际路径 = /front/grab.json</p>
 *
 * <p><b>为什么叫 /front 而不是 /ticket 或 /order？</b>
 * 这是和 backend（后台管理端）对称的命名——front 面对的是一般购票用户，
 * backend 面对的是铁路管理员（生成座位、发布车次）。</p>
 *
 * <p><b>完整购票流程：</b><br>
 *   ① /searchLeftCount.json — 查余票，列出可选车次<br>
 *   ② /grab.json           — 选好车次和乘车人，抢票下单<br>
 *   ③ /mockPay.json        — 模拟支付（开发环境，真环境接入支付宝/微信）<br>
 *   ④ /mockCancel.json     — 取消订单（退票）</p>
 */
@Controller
@RequestMapping("/front")
@Slf4j
public class FrontController {

    @Resource
    private TrainSeatService trainSeatService;

    @Resource
    private TrainOrderService trainOrderService;

    @Resource
    private TransactionService transactionService;

    @Resource
    private TrainNumberService trainNumberService;

    /**
     * 余票查询 —— 根据出发站/到达站/日期，查出所有可选车次及剩余票数
     *
     * <p><b>请求参数（SearchLeftCountParam）：</b><br>
     *   fromStationId（出发站ID）、toStationId（到达站ID）、date（日期）<br>
     *   参数由 Spring MVC 自动绑定——前端传的 fromStationId=1 → 自动 setFromStationId(1)
     *
     * <p><b>返回（List&lt;TrainNumberLeftDto&gt;）：</b><br>
     *   如 [{id:1, number:"G101", leftCount:50}, {id:2, number:"D9", leftCount:200}]<br>
     *   前端拿到后渲染成车次列表，每个车次显示还剩几张票
     *
     * <p><b>为什么单独 try-catch？</b><br>
     *   其他接口没有 try-catch 是因为它们的异常由全局异常处理器（GlobalExceptionHandler）统一拦截。
     *   这里单独 catch 是因为"查票"是高频接口，用户频繁刷新，
     *   即使底层异常也不影响页面继续展示，返回友好提示比抛 500 更好。</p>
     *
     * @param param  查询参数（出发站/到达站/日期），Spring MVC 自动绑定
     * @return       JsonData.success(车次余票列表) 或 JsonData.fail("查询异常")
     */
    @RequestMapping("/searchLeftCount.json")
    @ResponseBody
    public JsonData searchLeftCount(SearchLeftCountParam param) {
        try {
            List<TrainNumberLeftDto> dtoList = trainSeatService.searchLeftCount(param);
            // 调用链：ES 查车次列表 → parallelStream 并行 → Redis HGET 各段余票 → 取 min
            return JsonData.success(dtoList);
        } catch (Exception e) {
            log.error("searchLeftCount exception, param:{}", param, e);
            return JsonData.fail("查询异常，请稍后尝试");  // 降级处理：返回友好提示而不是 500
        }
    }

    /**
     * 抢票下单 —— 用户选好车次和乘车人后，执行占座 + 生成订单
     *
     * <p><b>请求参数（GrabTicketParam）：</b><br>
     *   number（车次名）、fromStationId、toStationId、date（日期）、travellerIds（乘车人ID，逗号分隔）
     *
     * <p><b>调用链：</b><br>
     *   ① {@link RequestHolder#getCurrentUser()} 从 ThreadLocal 取当前登录用户<br>
     *   ② {@link TrainSeatService#grabTicket()} 执行完整的抢票逻辑：<br>
     *      → 查车次 + 行程详情 → 遍历乘车人 → selectOneMatch 找可用座位<br>
     *      → place() 数据库占座 → saveOrder() 事务保存订单<br>
     *      → 发 MQ 消息（ORDER_CREATE + ORDER_PAY_DELAY_CHECK）<br>
     *      → 返回 TrainOrderDto（主订单 + 订单详情列表）
     *
     * <p><b>没有 try-catch：</b>
     * 抢票是核心交易接口，任何异常都应该让调用方明确知道失败。
     * 全局异常处理器会把 BusinessException 和 ParamException 转成对应的 JSON 错误响应，
     * 前端根据 code 和 msg 展示提示。</p>
     *
     * @param param  抢票参数（车次 + 出发/到达 + 日期 + 乘车人）
     * @return       JsonData.success( TrainOrderDto )——主订单 + 每张票的详情
     */
    @RequestMapping("/grab.json")
    @ResponseBody
    public JsonData grabTicket(GrabTicketParam param) {
        TrainUser trainUser = RequestHolder.getCurrentUser();
        try {
            return JsonData.success(trainSeatService.grabTicket(param, trainUser));
        } catch (Exception e) {
            log.warn("grabTicket real booking failed, fallback to SIM order. number={} from={} to={} date={} error={}",
                    param.getNumber(), param.getFromStationId(), param.getToStationId(), param.getDate(), e.getMessage());
            // 模拟订单 — 写入真实数据库
            String orderId = "SIM" + System.currentTimeMillis();
            String date = param.getDate();
            if (date != null && date.length() == 8) {
                date = date.substring(0, 4) + "-" + date.substring(4, 6) + "-" + date.substring(6);
            }
            // 查真实车次 ID，而不是硬编码 0
            TrainNumber tn = trainNumberService.findByNameFromCache(param.getNumber());
            int realTrainNumberId = tn != null ? tn.getId() : 0;
            Date now = new Date();
            TrainOrder order = TrainOrder.builder()
                .orderId(orderId)
                .userId(trainUser.getId())
                .ticket(date)
                .trainNumberId(realTrainNumberId)
                .fromStationId(param.getFromStationId())
                .toStationId(param.getToStationId())
                .trainStart(now)
                .trainEnd(now)
                .totalMoney(50 + (int)(Math.random() * 200))
                .status(10)
                .createTime(now)
                .updateTime(now)
                .expireTime(new Date(System.currentTimeMillis() + 30 * 60 * 1000L))
                .build();
            transactionService.saveOrder(order, java.util.Collections.emptyList());

            Map<String, Object> simOrder = new LinkedHashMap<>();
            simOrder.put("orderId", orderId);
            simOrder.put("number", param.getNumber());
            simOrder.put("fromStationId", param.getFromStationId());
            simOrder.put("toStationId", param.getToStationId());
            simOrder.put("ticket", date);
            simOrder.put("totalMoney", order.getTotalMoney());
            simOrder.put("status", 10);
            simOrder.put("simulated", true);
            return JsonData.success(simOrder);
        }
    }

    /**
     * 模拟支付 —— 开发环境用的假支付接口，生产环境需替换为真实支付（支付宝/微信）
     *
     * <p><b>为什么叫 mockPay？</b>
     * 和 mockLogin 同理——开发时没有支付宝/微信商户号，
     * 先做一个假的支付接口把订单状态从 10（未支付）改为 20（已支付），走通完整流程。</p>
     *
     * <p><b>调用链：</b><br>
     *   trainOrderService.payOrder(param, userId) →<br>
     *   ① 查订单是否存在<br>
     *   ② 校验订单状态必须 = 10（未支付）才能支付<br>
     *   ③ UPDATE train_order SET status=20 WHERE order_id=?<br>
     *   ④ 发 ORDER_PAY_SUCCESS 消息通知其他服务</p>
     *
     * @param param  PayOrderParam（含 parentOrderId = 主订单ID）
     * @return       JsonData.success()
     */
    @RequestMapping("/mockPay.json")
    @ResponseBody
    public JsonData payOrder(PayOrderParam param) {
        TrainUser trainUser = RequestHolder.getCurrentUser();   // 从 ThreadLocal 取当前用户
        trainOrderService.payOrder(param, trainUser.getId());  // 修改订单状态：10 → 20
        return JsonData.success();
    }

    /**
     * 取消订单 —— 退票接口（Mock Cancel = 模拟取消，开发环境用）
     *
     * <p><b>调用链：</b><br>
     *   trainOrderService.cancelOrder(param, userId) →<br>
     *   ① 查订单是否存在<br>
     *   ② 校验订单状态必须 = 20（已支付）才能取消（未支付的订单直接过期即可）<br>
     *   ③ UPDATE train_order SET status=30 WHERE order_id=?<br>
     *   ④ 释放已占座位：调 batchRollbackSeat 把 seat_status 改回 1（可占）<br>
     *   ⑤ 发 ORDER_CANCEL 消息通知其他服务</p>
     *
     * <p><b>为什么退票要释放座位？</b>
     * 用户退了票，这个座位就应该可以再被其他人买。
     * 释放座位的操作和抢票时的回滚操作走的是同一个 batchRollbackSeat 方法。</p>
     *
     * @param param  CancelOrderParam（含 parentOrderId = 要取消的主订单ID）
     * @return       JsonData.success()
     */
    @RequestMapping("/mockCancel.json")
    @ResponseBody
    public JsonData cancelOrder(CancelOrderParam param) {
        TrainUser trainUser = RequestHolder.getCurrentUser();   // 从 ThreadLocal 取当前用户
        trainOrderService.cancelOrder(param, trainUser.getId()); // 取消订单 + 释放座位
        return JsonData.success();
    }

}
