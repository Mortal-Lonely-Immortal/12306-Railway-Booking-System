package com.next.orderDao;

import com.next.model.TrainOrderDetail;
import java.util.List;

public interface TrainOrderDetailMapper {
    int deleteByPrimaryKey(Long id);

    int insert(TrainOrderDetail record);

    int insertSelective(TrainOrderDetail record);

    TrainOrderDetail selectByPrimaryKey(Long id);

    int updateByPrimaryKeySelective(TrainOrderDetail record);

    int updateByPrimaryKey(TrainOrderDetail record);

    /**
     * 根据父订单号列表查所有订单详情（one parent_order → many details）
     * 如父订单"O2026..."下买了3张票，返回3条 TrainOrderDetail
     *
     * @param orderIdList  父订单号列表（如 ["O20260531...", "O20260530..."]）
     * @return             所有关联的订单详情
     */
    List<TrainOrderDetail> getByParentOrderIdList(List<String> orderIdList);
}