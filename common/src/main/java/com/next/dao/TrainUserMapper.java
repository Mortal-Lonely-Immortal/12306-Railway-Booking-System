package com.next.dao;

import com.next.model.TrainUser;
import java.util.List;

public interface TrainUserMapper {
    int deleteByPrimaryKey(Long id);

    int insert(TrainUser record);

    int insertSelective(TrainUser record);

    TrainUser selectByPrimaryKey(Long id);

    int updateByPrimaryKeySelective(TrainUser record);

    int updateByPrimaryKey(TrainUser record);

    // ★ 补漏：原 Mapper 没有这个方法。前端用户列表页拉数据需要查全表，不加这个 MyBatis 没法执行 getAll SQL
    List<TrainUser> getAll();                                       // getAll = 查询 train_user 表全部记录

    TrainUser selectByTelephone(String telephone);                  // selectByTelephone = 按手机号查用户（登录/注册去重用）

    TrainUser selectByStudentId(String studentId);                  // selectByStudentId = 按学号查用户（登录/注册去重用）

    int updatePassword(@org.apache.ibatis.annotations.Param("id") Long id,
                        @org.apache.ibatis.annotations.Param("password") String password);  // 明文密码升级为 BCrypt 哈希
}