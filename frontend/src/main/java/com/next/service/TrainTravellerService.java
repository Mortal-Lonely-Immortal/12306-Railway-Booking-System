package com.next.service;

import com.google.common.collect.Lists;
import com.next.dao.TrainTravellerMapper;
import com.next.dao.TrainUserTravellerMapper;
import com.next.model.TrainTraveller;
import com.next.model.TrainUserTraveller;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 乘车人 Service（Traveller = 旅行者/乘车人 = 坐车的那个人）
 *
 * TrainUser（用户）vs TrainTraveller（乘车人）的区别：
 *
 *   TrainUser = 登录账号。一个人只有一个账号，账号里有钱包、有订单。
 *   TrainTraveller = 乘车人。一个账号下可以绑定多个乘车人（自己+家人+同事），
 *   抢票时为每个乘车人单独占座出票。
 *
 *   场景举例：
 *     你（用户）在 12306 上给爸妈（2 个乘车人）买票，
 *     登录的是你的账号（TrainUser），坐车的是你爸妈（TrainTraveller）。
 *     一个 TrainUser 可以关联 N 个 TrainTraveller，一个 TrainTraveller
 *     也可以被多个 TrainUser 添加（比如你和你姐都绑定了你妈）。
 *
 * 数据库表结构：
 *   train_user（用户表）           ← 登录账号
 *      ↑
 *   train_user_traveller（关联表）  ← many-to-many，存 userId → travellerId 映射
 *      ↑
 *   train_traveller（乘车人表）      ← 乘车人身份信息（姓名 / 身份证号 / 手机号）
 */
@Service
public class TrainTravellerService {

    @Resource
    private TrainTravellerMapper trainTravellerMapper;  // 乘车人表 Mapper

    @Resource
    private TrainUserTravellerMapper trainUserTravellerMapper;  // 用户-乘车人关联表 Mapper

    /**
     * 根据用户 ID 查询该用户绑定的所有乘车人列表
     *
     * 为什么分两步查而不是一次 JOIN？
     *   虽然一次 JOIN 也能拿到数据，但这里：
     *   ① 先 trainUserTravellerMapper.getByUserId(userId) → 拿到该用户绑定的乘车人 ID 列表
     *   ② 再 trainTravellerMapper.getByIdList(idList)     → 根据 ID 列表批量查出乘车人详情
     *
     *   分两步查的好处是职责清晰——train_user_traveller 表只管"谁绑了谁"的映射关系，
     *   train_traveller 表只管乘车人信息。如果以后要做"批量查多个用户的乘车人"，
     *   第一步只需要改关联表查询，不需要动乘车人表。
     *
     *   而且 getByIdList 本身是 WHERE id IN (...)，一次 SQL 查所有乘车人，
     *   不会出现 N+1 问题。
     *
     * @param userId  当前登录用户 ID
     * @return        该用户绑定的所有乘车人列表（查不到返回空 List，不返回 null）
     */
    public List<TrainTraveller> getByUserId(long userId) {
        // 第一步：通过关联表查出该用户绑定的所有乘车人 ID
        List<Long> travellerIdList = trainUserTravellerMapper.getByUserId(userId);

        // CollectionUtils.isEmpty → 查不到乘车人 → 返回空 List
        // 不返回 null 的好处：调用方可以直接 for 循环，不用判空
        if (CollectionUtils.isEmpty(travellerIdList)) {
            return Lists.newArrayList();  // Guava Lists.newArrayList() = new ArrayList<>()
        }

        // 第二步：根据 ID 列表批量查询乘车人详细信息
        return trainTravellerMapper.getByIdList(travellerIdList);
    }

    /**
     * 添加乘车人——同时写 train_traveller（详情表）和 train_user_traveller（关联表）
     */
    public TrainTraveller save(TrainTraveller traveller, long userId) {
        trainTravellerMapper.insertSelective(traveller);
        TrainUserTraveller link = new TrainUserTraveller();
        link.setUserId(userId);
        link.setTravellerId(traveller.getId());
        trainUserTravellerMapper.insert(link);
        return traveller;
    }
}
