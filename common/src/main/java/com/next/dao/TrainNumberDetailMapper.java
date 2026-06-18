package com.next.dao;

// @Param（参数注解）：MyBatis 注解，给 SQL 里的参数起名字
import org.apache.ibatis.annotations.Param;

import com.next.model.TrainNumberDetail;
// List（有序列表）：Java 集合框架的接口
import java.util.List;

public interface TrainNumberDetailMapper {
    int deleteByPrimaryKey(Integer id);

    int insert(TrainNumberDetail record);

    int insertSelective(TrainNumberDetail record);

    TrainNumberDetail selectByPrimaryKey(Integer id);

    int updateByPrimaryKeySelective(TrainNumberDetail record);

    int updateByPrimaryKey(TrainNumberDetail record);

    /**
     * 查全部车次详情（所有车次的全部行程段）
     */
    List<TrainNumberDetail> getAll();

    /**
     * 按车次 ID 查该车次的所有行程段
     * 如查 G101 的所有停站：北京→济南、济南→南京、南京→上海
     */
    List<TrainNumberDetail> getByTrainNumberId(@Param("trainNumberId") Integer trainNumberId);
}