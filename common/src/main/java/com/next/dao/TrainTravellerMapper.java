package com.next.dao;

import com.next.model.TrainTraveller;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface TrainTravellerMapper {
    int deleteByPrimaryKey(Long id);

    int insert(TrainTraveller record);

    int insertSelective(TrainTraveller record);

    TrainTraveller selectByPrimaryKey(Long id);

    int updateByPrimaryKeySelective(TrainTraveller record);

    int updateByPrimaryKey(TrainTraveller record);

    // 【新增】报错 "getByIdList is undefined" 缺的就是这个
    // @Param("idList") → 对应 XML 里的 #{idList}，MyBatis 遍历 List 需要显式参数名
    List<TrainTraveller> getByIdList(@Param("idList") List<Long> idList);

    List<TrainTraveller> getAll();
}