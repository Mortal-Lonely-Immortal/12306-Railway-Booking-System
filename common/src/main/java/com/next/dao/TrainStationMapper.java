package com.next.dao;

// @Param（参数注解）：MyBatis 注解，给 SQL 里的参数起名字
import org.apache.ibatis.annotations.Param;
import java.util.List;
import java.util.Map;
import com.next.model.TrainStation;

public interface TrainStationMapper {
    int deleteByPrimaryKey(Integer id);

    int insert(TrainStation record);

    int insertSelective(TrainStation record);

    TrainStation selectByPrimaryKey(Integer id);

    int updateByPrimaryKeySelective(TrainStation record);

    int updateByPrimaryKey(TrainStation record);

    /**
     * 根据车站 ID 查所属城市 ID（给 TrainStationService.getCityIdByStationId 调用）
     * 只查 city_id 一列，不走 BaseResultMap，直接用 Integer 接收
     */
    Integer getCityIdByStationId(@Param("stationId") Integer stationId);

    List<TrainStation> getAll();

    /**
     * 查所有车站，带省市区信息——用于车站树
     */
    List<Map<String, Object>> getAllWithProvince();
}