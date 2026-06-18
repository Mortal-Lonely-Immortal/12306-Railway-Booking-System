package com.next.dao;

import com.next.model.SysUser;

public interface SysUserMapper {

    /** 根据主键删除用户 */
    int deleteByPrimaryKey(Integer id);

    /** 插入用户（全字段） */
    int insert(SysUser record);

    /** 插入用户（只插入非空字段） */
    int insertSelective(SysUser record);

    /** 根据主键查询用户 */
    SysUser selectByPrimaryKey(Integer id);

    /** 根据主键更新用户（只更新非空字段） */
    int updateByPrimaryKeySelective(SysUser record);

    /** 根据主键更新用户（全字段更新） */
    int updateByPrimaryKey(SysUser record);
}