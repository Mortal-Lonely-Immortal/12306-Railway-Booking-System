package com.next.service;

// TrainCityMapper（城市表 Mapper）：MBG 生成的数据访问接口，对 train_city 表的增删改查
import com.next.dao.TrainCityMapper;
// BusinessException（业务异常）：自定义异常，业务规则不通过时抛
import com.next.exception.BusinessException;
// TrainCity：MBG 生成的 Model 类，对应 train_city 表的每一行记录
import com.next.model.TrainCity;
// TrainCityParam：前端传来的城市参数对象（带 @NotBlank @Length 校验）
import com.next.param.TrainCityParam;
// BeanValidator（Bean 校验器）：执行参数对象上的校验注解，不通过抛 ParamException
import com.next.util.BeanValidator;
// @Service（服务层注解）：Spring 注解，标记这是一个 Service 层 Bean，会被 Spring 扫描管理
import org.springframework.stereotype.Service;

// @Resource（资源注入）：Java 标准的依赖注入注解，按名称把 Mapper Bean 注入进来
//   和 @Autowired 作用一样，@Resource 是 Java 标准、@Autowired 是 Spring 专属
import javax.annotation.Resource;
import java.util.List;

/**
 * 城市 Service（Service = 服务层 = 业务逻辑层）
 *
 * Service 层是什么？
 *   Controller 收到请求 → 调 Service（这里写业务逻辑、参数校验、规则判断）
 *   → Service 调 Mapper（只负责操作数据库）
 *
 * 本 Service 负责 train_city 表（城市信息，如北京、上海、广州）的增改查：
 *   查全部、新增城市、修改城市
 */
@Service          // 声明：这是一个 Service，Spring 帮我管理
public class TrainCityService {

    /** 注入 TrainCityMapper，用 @Resource 按名称自动装配 */
    @Resource
    private TrainCityMapper trainCityMapper;

    /**
     * 查全部城市列表
     * 城市数据很少（全国就几百个），直接全查，不需要分页
     */
    public List<TrainCity> getAll() {
        return trainCityMapper.getAll();
    }

    /**
     * 新增城市
     *
     * 步骤：
     *   ① BeanValidator.check() 校验参数（name 不能为空、不能超长）
     *   ② 检查是否已存在同名城市 → 存在抛异常
     *   ③ 用 Builder 模式构建 TrainCity 对象 → insertSelective 插入数据库
     *
     * @param param  前端传来的城市参数（name 必填）
     */
    public void save(TrainCityParam param) {
        // 第①步：校验参数
        BeanValidator.check(param);
        // 第②步：查重——同名城市已存在？checkExist(name, id)：
        //   id 为 null（新增时没 id）时只按 name 查，存在同名则返回 true → 抛异常
        if (checkExist(param.getName(), param.getId())) {
            throw new BusinessException("存在相同名称的城市");
        }
        // 第③步：构建对象并插入
        // Builder（建造者模式）：链式调用设值，最后 build() 产出对象
        TrainCity trainCity = TrainCity.builder()
            .name(param.getName())           // 城市名
            .build();                        // 组装完成，产出 TrainCity 对象
        // insertSelective（选择性插入）：只插入非 null 字段，null 字段用数据库默认值
        trainCityMapper.insertSelective(trainCity);
    }

    /**
     * 修改城市
     *
     * 步骤：
     *   ① 校验参数
     *   ② 查重——同名同 ID 是否已存在（防止改成和另一条记录重名）
     *   ③ 查这条记录在不在 → 不在抛异常
     *   ④ 构建对象 → updateByPrimaryKeySelective 更新
     *
     * @param param  前端传来的城市参数（id + name 必填）
     */
    public void update(TrainCityParam param) {
        // 第①步：校验参数
        BeanValidator.check(param);
        // 第②步：查重——另一个城市已经叫这个名字了？
        if (checkExist(param.getName(), param.getId())) {
            throw new BusinessException("存在相同名称的城市");
        }
        // 第③步：查这条记录是否在数据库存在
        // selectByPrimaryKey（按主键查询）：根据 id 查一条记录
        TrainCity before = trainCityMapper.selectByPrimaryKey(param.getId());
        if (before == null) {
            throw new BusinessException("待更新的城市不存在");
        }
        // 第④步：构建对象并更新
        TrainCity trainCity = TrainCity.builder()
            .id(param.getId())               // 主键 ID（根据这个 ID 找要改哪条）
            .name(param.getName())           // 新城市名
            .build();
        // updateByPrimaryKeySelective（按主键选择性更新）：只更新非 null 字段
        trainCityMapper.updateByPrimaryKeySelective(trainCity);
    }

    // ★ 补漏：原 Service 只有 save/update，缺删除方法，trainCity.jsp 删除功能需要这里
    /**
     * 删除城市（delete = 删除）
     *
     * 步骤：
     *   ① 按主键查这条城市记录在不在 → 不在抛异常（防重复删除或非法 ID）
     *   ② deleteByPrimaryKey（按主键删除）：MyBatis 自动生成的方法 → DELETE FROM train_city WHERE id=?
     *
     * @param id  城市主键 ID（Integer 类型，前端 AJAX 通过 ?id=3 传过来）
     */
    public void delete(Integer id) {
        TrainCity before = trainCityMapper.selectByPrimaryKey(id);
        if (before == null) {
            throw new BusinessException("待删除的城市不存在");
        }
        trainCityMapper.deleteByPrimaryKey(id);
    }

    /**
     * 检查同名城市是否已存在
     *
     * countByNameAndId(name, id)：Mapper 的 SQL 方法
     *   - id 有值 → 查 "除了自己之外有没有同名"（修改时的去重）
     *   - id 为 null → 查 "有没有叫这个名字的"（新增时的去重）
     *
     * @param name         城市名
     * @param trainCityId  城市 ID（新增时为 null，修改时传已有 ID）
     * @return             true=已存在 false=不存在
     */
    private boolean checkExist(String name, Integer trainCityId) {
        return trainCityMapper.countByNameAndId(name, trainCityId) > 0;
    }

}
