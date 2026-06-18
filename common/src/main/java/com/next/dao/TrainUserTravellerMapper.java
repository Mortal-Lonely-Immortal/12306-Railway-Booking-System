package com.next.dao;

import com.next.model.TrainUserTraveller;
import org.apache.ibatis.annotations.Param;  // 【新增】@Param 注解，绑定方法参数名到 SQL #{userId}

import java.util.List;                        // 【新增】List<Long> 返回值——getByUserId 返回多个 travellerId

public interface TrainUserTravellerMapper {
    int deleteByPrimaryKey(Long id);

    int insert(TrainUserTraveller record);

    int insertSelective(TrainUserTraveller record);

    TrainUserTraveller selectByPrimaryKey(Long id);

    int updateByPrimaryKeySelective(TrainUserTraveller record);

    int updateByPrimaryKey(TrainUserTraveller record);

    // 【新增】根据用户ID查询绑定的所有乘车人ID
    // List<Long>   — 返回 traveller_id 列表（一个用户可能绑定多个乘车人）
    // @Param("userId") — 对应 XML 里的 #{userId}，不加这个注解 MyBatis 认不出参数名
    List<Long> getByUserId(@Param("userId") long userId);
}