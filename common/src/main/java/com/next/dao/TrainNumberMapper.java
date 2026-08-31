package com.next.dao;

// @Param（参数注解）：MyBatis 注解，给 SQL 里的参数起名字
import org.apache.ibatis.annotations.Param;

import com.next.model.TrainNumber;
// List（有序列表）：Java 集合框架的接口
import java.util.List;
// Map（键值对映射）：HashMap 的接口，多表 JOIN 结果用 Map 接收
import java.util.Map;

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

    /**
     * 查所有车次的停靠站序列（车次 + 站点 + 站序 + 时刻）
     * 用于建 Neo4j 图谱的 Train 节点和 STOPS_AT 边，一次 JOIN 把 ~7.6 万条停靠记录全查出来。
     */
    List<Map<String, Object>> getAllTrainStops();
}