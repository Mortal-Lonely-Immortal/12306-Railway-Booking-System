package com.next.dao;

// @Param（参数注解）：MyBatis 注解，给 SQL 里的参数起名字，如 #{name} 对应 @Param("name")
import org.apache.ibatis.annotations.Param;

import com.next.model.TrainCity;

// List（有序列表）：Java 集合框架的接口
import java.util.List;

public interface TrainCityMapper {
    int deleteByPrimaryKey(Integer id);

    int insert(TrainCity record);

    int insertSelective(TrainCity record);

    TrainCity selectByPrimaryKey(Integer id);

    int updateByPrimaryKeySelective(TrainCity record);

    int updateByPrimaryKey(TrainCity record);

    /**
     * 查全部城市（MBG 不生成全表查询，需要手写 + 配 XML）
     * Service 的 getAll() 调它 → 返回所有城市供前端下拉框/列表展示
     */
    List<TrainCity> getAll();

    /**
     * 按名称 + ID 查同名记录数（MBG 不生成组合条件查询，需要手写 + 配 XML）
     *
     * 新增时：ID 为 null → SQL 只查 name → "有人叫这个名了吗？"
     * 修改时：ID 有值   → SQL 查 name 相同且 id 不等于自己 → "除了我之外还有人叫这个名吗？"
     */
    int countByNameAndId(@Param("name") String name, @Param("trainCityId") Integer trainCityId);

}