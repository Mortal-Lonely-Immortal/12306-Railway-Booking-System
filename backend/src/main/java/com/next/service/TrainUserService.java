package com.next.service;

import com.next.dao.TrainUserMapper;
import com.next.exception.BusinessException;
import com.next.model.TrainUser;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

// ★★★★★ 补漏说明 ★★★★★
// 原项目没有这个 Service 类，Controller 直接注入 Mapper（跨层调用，不符合三层架构）。
// 用户模块的 TrainUserController 补了 list/save/update/delete 四个接口后，
// 必须有对应的 Service 来承接业务逻辑（存在性校验、异常抛出），不能把这些逻辑写在 Controller 里。
// 所以新建本文件，充当 Controller 和 Mapper 之间的标准业务层。
// ★★★★★★★★★★★★★★

/**
 * 用户 Service（TrainUser = 火车票系统注册用户，Service = 业务逻辑层）
 *
 * 负责 train_user 表的增删改查。
 * 用户指注册购票账号的人（手机号、邮箱、密码），和乘客（乘车人）是两个概念——
 * 一个用户可以给多个乘客买票。
 *
 * update 和 delete 先 selectByPrimaryKey 查一下记录在不在，不在就抛 BusinessException，
 * 不能直接硬删——万一前端传了个不存在的 id，至少要给用户一个明确的错误提示。
 */
@Service                                                            // @Service：声明为 Spring 业务层 Bean，和 @Controller/@Repository 同属 @Component 的语义化别名
public class TrainUserService {

    @Resource                                                       // @Resource：Spring 自动注入 TrainUserMapper 实例（IoC/DI）
    private TrainUserMapper trainUserMapper;                         // 用户 Mapper（MyBatis 数据访问接口，操作 train_user 表）

    // ★ 补漏：Mapper 原来没有 getAll()。前端列表页需要一次性查出所有用户数据，
    // 所以在 TrainUserMapper 接口和 TrainUserMapper.xml 里各补了一个 getAll。
    /**
     * 查询所有用户（get = 获取，All = 全部）
     */
    public List<TrainUser> getAll() {                                // List<TrainUser>：返回用户对象列表，Spring 序列化为 JSON 数组给前端
        return trainUserMapper.getAll();                             // 调 Mapper 的 getAll，背后是 SQL "select * from train_user"
    }

    // ★ 补漏：原项目没这个方法。前端新增用户弹窗提交后调 save.json → Controller.save() → Service.save()
    /**
     * 新增用户（save = 保存/新增）
     *
     * insertSelective：MyBatis 动态 SQL，只插入 param 中非 null 的字段，其余字段走数据库默认值。
     * 和 insert 的区别——insert 会把 null 也写进 SQL（覆盖默认值），insertSelective 不会。
     */
    public void save(TrainUser param) {                              // TrainUser：用户 Model，Spring 自动绑定前端 JSON → Java 对象
        trainUserMapper.insertSelective(param);                      // 调 Mapper 的 insertSelective，动态生成 INSERT 语句
    }

    // ★ 补漏：原项目没这个方法。前端编辑用户弹窗确认后调 update.json → Controller.update() → Service.update()
    /**
     * 更新用户（update = 更新/修改）
     *
     * 先查后改——selectByPrimaryKey 查出旧记录，不存在就抛 BusinessException，
     * 存在则 updateByPrimaryKeySelective 只更新非 null 字段。
     */
    public void update(TrainUser param) {
        TrainUser before = trainUserMapper.selectByPrimaryKey(param.getId()); // 按主键 id 查出旧记录
        if (before == null) {                                        // 查不到说明 id 不存在（可能已被删除或前端传错）
            throw new BusinessException("用户不存在");               // BusinessException = 项目自定义业务异常，全局异常处理器会转成 JSON 错误返回
        }
        trainUserMapper.updateByPrimaryKeySelective(param);          // 动态 UPDATE，只更新非 null 字段，null 字段保持原值不变
    }

    // ★ 补漏：原项目没这个方法。前端删除确认后调 delete.json?id=xxx → Controller.delete() → Service.delete()
    /**
     * 删除用户（delete = 删除）
     *
     * 先查后删——防止删不存在的记录，给前端一个明确的错误反馈。
     */
    public void delete(Long id) {                                    // Long id：train_user 表主键是 BIGINT，对应 Java Long
        TrainUser before = trainUserMapper.selectByPrimaryKey(id);   // 先查出旧记录
        if (before == null) {
            throw new BusinessException("用户不存在");
        }
        trainUserMapper.deleteByPrimaryKey(id);                      // 按主键物理删除（不是软删除）
    }
}
