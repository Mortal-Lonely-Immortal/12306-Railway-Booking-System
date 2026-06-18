// package（包声明）：Java 文件第一条语句，声明当前文件属于 com.next.service 包
package com.next.service;

// import（导入）：告诉编译器"我要用别的包里的类"
// TrainType（车型枚举）：CRH2=1220座、CRH5=1244座，用来根据车型名查座位数
import com.next.common.TrainType;
// TrainNumberMapper（车次 Mapper）：数据访问接口，对 train_number 表的增删改查
import com.next.dao.TrainNumberMapper;
// BusinessException（业务异常）：自定义异常，业务规则不通过时抛
import com.next.exception.BusinessException;
// TrainNumber（车次 Model）：对应 train_number 表的一条记录
import com.next.model.TrainNumber;
// TrainNumberParam（车次参数对象）：前端传来的车次 JSON 参数（带 @NotBlank @Min @Max 校验）
import com.next.param.TrainNumberParam;
// BeanValidator（Bean 校验器）：执行参数对象上的校验注解，不通过抛 ParamException
import com.next.util.BeanValidator;
// @Service（服务层注解）：Spring 注解，标记这是一个 Service Bean——Spring 启动时自动扫描并 new 实例
import org.springframework.stereotype.Service;

// @Resource（资源注入）：Java 标准依赖注入注解，标记在字段上，Spring 自动从容器里找 Bean 赋值给它
import javax.annotation.Resource;
// List（有序列表）：Java 集合框架的接口，ArrayList 和 LinkedList 都实现了它
import java.util.List;

/**
 * 车次 Service（TrainNumber = 车次/列车编号，如 G101、D311）
 *
 * 车次（TrainNumber）是什么？
 *   一条线路的定义——"G101 次列车，车型为 CRH2，起点北京、终点上海"。
 *   车次只管"这是哪趟车、什么车型"，不管具体的途经站和时刻表（那是 TrainNumberDetail 的活）。
 *
 * 一张 train_number 表长这样：
 *   | id | name  | train_type | type | seat_num | from_station_id | to_station_id | ...
 *   | 1  | G101  | CRH2       | 1    | 1220     | 1 (北京)         | 3 (上海)       | ...
 *
 * 字段含义：
 *   name       → 车次编号（G=高铁 D=动车 K=普快）
 *   trainType  → 车型名称（CRH2 / CRH5，决定了这趟车有多少座位）
 *   type       → 车次类型数字编号（1=高铁 2=动车 3=普快 4=其他），和 name 的首字母对应
 *   seatNum    → 座位总数（由车型决定，如 CRH2 → 1220，CRH5 → 1244）
 *
 * 本 Service 负责 train_number 表的增改查。
 */
@Service                                                // @Service：声明这是一个 Service Bean
public class TrainNumberService {                        // public class：public=任何地方都能访问，class=定义一个类

    /**
     * 车次 Mapper——通过 MyBatis 操作 train_number 表
     *
     * @Resource 语法解释：
     *   @Resource     → Java 标准的依赖注入注解（javax.annotation），贴在字段上
     *   private       → 访问修饰符：只有本类能用，外部不能直接 obj.trainNumberMapper
     *   TrainNumberMapper → 字段类型：这是一个接口，运行时 Spring 注入的是 MyBatis 生成的代理对象
     *   trainNumberMapper → 字段名（驼峰命名：首字母小写）
     */
    @Resource
    private TrainNumberMapper trainNumberMapper;

    /**
     * 查全部车次列表
     *
     * 方法签名逐词拆解：
     *   public               → 访问修饰符：谁都能调
     *   List<TrainNumber>    → 返回类型：装着 TrainNumber 对象的 List（泛型，读作"List of TrainNumber"）
     *   getAll()             → 方法名（驼峰命名）
     *
     * return trainNumberMapper.getAll() 拆解：
     *   return → 返回语句：把右边算出的值丢给调用方，方法到此结束
     *   trainNumberMapper → 上面注入的 Mapper 字段
     *   .getAll()         → 调 Mapper 的 getAll 方法，执行 "select * from train_number"
     */
    public List<TrainNumber> getAll() {
        return trainNumberMapper.getAll();
    }

    /**
     * 新增车次
     *
     * 流程：
     *   ① Bean 校验参数（name 不能为空、type 必须在 1~4 之间等）
     *   ② 查是否已存在同名车次 → 存在则抛异常
     *   ③ 用 Builder 模式构建 TrainNumber 对象
     *   ④ insertSelective 插入数据库
     *
     * void 是什么？
     *   void = 没有返回值。方法干完活就结束，不返回任何东西给调用方。
     *   如果方法要返回东西，void 就换成具体的类型，如 String、int、List<T> 等。
     *
     * @param param  前端传来的车次参数（name="G101" trainType="CRH2" type=1）
     */
    public void save(TrainNumberParam param) {
        // 第①步：校验参数——调 BeanValidator.check(param)，校验注解上的规则
        //   param.name 上标了 @NotBlank → 如果是 "" 或 null → 校验失败抛 ParamException
        //   param.type 上标了 @Min(1) @Max(4) → 如果是 0 或 7 → 校验失败抛 ParamException
        //   check() 方法签名：public static void check(Object param) throws ParamException
        //   static = 不依赖实例，直接类名.method() 调用
        //   如果校验不通过，下面代码不会执行（异常直接往上抛）
        BeanValidator.check(param);

        // 第②步：查重——findByName 按车次编号查是否已有同名记录
        //   param.getName() → 拿到车次编号，如 "G101"
        //   trainNumberMapper.findByName("G101") → SQL: select * from train_number where name='G101'
        //   origin 是这个方法的局部变量，类型是 TrainNumber，存查询结果
        TrainNumber origin = trainNumberMapper.findByName(param.getName());
        // if 语句拆解：
        //   if (条件) → 条件运算的结果是 true 或 false（boolean 类型）
        //   origin != null → 不等于 null = 数据库里已经有这条记录了 = 重名了
        //   != 是"不等于"运算符（! = not，= = equal）
        //   { ... }     → 大括号括起来的是 if 的"代码块"——条件为 true 时才执行
        if (origin != null) {
            // throw 关键字：抛异常（主动制造一个异常往上扔）
            //   抛了异常后，当前方法立即终止，后续代码不会执行
            // new BusinessException("车次已存在")：new = 创建一个 BusinessException 对象
            //   构造方法参数 "车次已存在" 是异常消息，最终会返回给前端
            throw new BusinessException("车次已存在");
        }   // if 语句块结束

        // 第③步：构建车次对象（Builder 建造者模式）
        // TrainNumber.builder() 语法拆解：
        //   TrainNumber        → 类名
        //   .builder()         → 静态方法（由 @Builder 注解自动生成），返回一个 TrainNumberBuilder 对象
        //   .name(...)         → Builder 上的设值方法，给 name 字段赋值，返回 Builder 自身（可以继续链式调用）
        //   .trainType(...)    → 设车型字段
        //   .type(...)         → 设类型编号字段
        //   .seatNum(...)      → 设座位数字段
        //   .build()           → 结束链式调用，用上面设好的值 new 一个 TrainNumber 对象
        //
        // 各字段赋值解释：
        //   param.getName()         → 车次编号，如 "G101"
        //   param.getTrainType()    → 车型名称，如 "CRH2"
        //   param.getType().shortValue() → Integer 转 short
        //     param.getType()       → 拿到 Integer 对象（如 Integer=1）
        //     .shortValue()         → Integer 的方法，把值转成 short 基本类型（Short 是包装类，short 是基本类型）
        //     为什么要转？             → TrainNumber 表里 type 字段是 SMALLINT → Java 类型是 Short
        //   TrainType.fromDbValue(param.getTrainType()).getCount() → 根据车型名算座位数
        //     TrainType.valueOf("CRH2") → 枚举的静态方法，根据名字找到对应的枚举常量 CRH2
        //     .getCount()               → 拿到该车型的座位数（@Getter 生成的 getter → CRH2.getCount() = 1220）
        TrainNumber trainNumber = TrainNumber.builder()
            .name(param.getName())                                              // 车次编号
            .trainType(param.getTrainType())                                    // 车型名称
            .type(deriveType(param.getName()))                                  // 类型编号：从车次编号首字母推导（G→1 D→2 K→3）
            .fromStationId(param.getFromStationId())                            // 出发站 ID
            .fromCityId(param.getFromCityId())                                  // 出发城市 ID
            .toStationId(param.getToStationId())                                // 到达站 ID
            .toCityId(param.getToCityId())                                      // 到达城市 ID
            .seatNum(TrainType.fromDbValue(param.getTrainType()).getCount())        // 根据车型查座位总数
            .build();                                                           // 组装完成，产出 TrainNumber 对象

        // 第④步：插入数据库——insertSelective（选择性插入）
        //   只插入非 null 字段，null 字段用数据库默认值
        //   比如新增时 id 是 null（不传），数据库自增主键自动分配
        trainNumberMapper.insertSelective(trainNumber);
    }

    /**
     * 修改车次
     *
     * 和新增的区别：
     *   第②步查重时多了一个"不是我自己的条件"——同名但 ID 不一样才算重名。
     *   还有第③步构建对象时带了 .id()——指定要更新哪条记录。
     *
     * @param param  前端传来的车次参数（id + name + trainType + type 都必须有值）
     */
    public void update(TrainNumberParam param) {
        // 第①步：校验参数（和新增一样）
        BeanValidator.check(param);

        // 第②步：查重——查除了自己之外有没有同名车次
        TrainNumber origin = trainNumberMapper.findByName(param.getName());
        // 条件拆解：
        //   origin != null                           → 数据库里有叫这个名字的记录
        //   &&                                       → 逻辑"与"运算符（AND）：两边都为 true 才为 true
        //                                              如果左边已经 false，右边不再计算（短路）
        //   !origin.getId().equals(param.getId())    → "origin 的 id 不等于我传进来的 id"
        //     origin.getId()                         → 拿到数据库中已有记录的 ID
        //     param.getId()                          → 拿到前端传来的要修改的记录的 ID
        //     .equals(...)                           → String/Integer 等引用类型的比较方法（不是用 ==）
        //     !                                      → 逻辑"非"运算符（NOT）：取反，true→false，false→true
        //   合起来：有同名(&ID不同) → 重名，抛异常
        if (origin != null && !origin.getId().equals(param.getId())) {
            throw new BusinessException("车次已存在");
        }

        // 第③步：构建车次对象（Builder 模式，和新增一样，但多了 .id() 指定主键）
        // .id(param.getId()) → 指定主键 ID，告诉数据库"我要改这条记录"
        TrainNumber trainNumber = TrainNumber.builder()
            .id(param.getId())                                                  // 主键 ID——根据这个确定改哪条
            .name(param.getName())                                              // 新车次编号
            .trainType(param.getTrainType())                                    // 新车型名称
            .type(deriveType(param.getName()))                                  // 类型编号：从车次编号首字母推导
            .fromStationId(param.getFromStationId())                            // 出发站 ID
            .fromCityId(param.getFromCityId())                                  // 出发城市 ID
            .toStationId(param.getToStationId())                                // 到达站 ID
            .toCityId(param.getToCityId())                                      // 到达城市 ID
            .seatNum(TrainType.fromDbValue(param.getTrainType()).getCount())        // 新座位总数
            .build();

        // 第④步：按主键选择性更新——只更新非 null 字段
        trainNumberMapper.updateByPrimaryKeySelective(trainNumber);
    }

    /**
     * 删除车次
     */
    /**
     * 从车次编号首字母推导类型编号：G→1(高铁) D→2(动车) K→3(普快) 其他→4
     */
    private short deriveType(String name) {
        if (name == null || name.isEmpty()) return 4;
        char c = name.charAt(0);
        if (c == 'G') return 1;
        if (c == 'D') return 2;
        if (c == 'K') return 3;
        return 4;
    }

    public void delete(Integer id) {
        TrainNumber before = trainNumberMapper.selectByPrimaryKey(id);
        if (before == null) {
            throw new BusinessException("车次不存在");
        }
        trainNumberMapper.deleteByPrimaryKey(id);
    }

}
