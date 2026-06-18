package com.next.dao;

// @Param（参数注解）：MyBatis 注解，给 SQL 里的参数起名字
import org.apache.ibatis.annotations.Param;

import com.next.model.TrainNumber;
// List（有序列表）：Java 集合框架的接口
import java.util.List;

public interface TrainNumberMapper {
    int deleteByPrimaryKey(Integer id);

    int insert(TrainNumber record);

    int insertSelective(TrainNumber record);

    TrainNumber selectByPrimaryKey(Integer id);

    int updateByPrimaryKeySelective(TrainNumber record);

    int updateByPrimaryKey(TrainNumber record);

    /**
     * 查全部车次（MBG 不生成全表查询，手写）
     */
    List<TrainNumber> getAll();

    /**
     * 按车次编号查一条记录（用于新增/修改时查重）
     */
    TrainNumber findByName(@Param("name") String name);

    List<String> findNamesByStationPair(@Param("fromStationId") Integer fromStationId, @Param("toStationId") Integer toStationId);
}