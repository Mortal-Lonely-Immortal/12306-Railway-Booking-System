// package（包声明）：Java 文件的第一条语句，声明当前文件属于哪个包（文件夹路径）
// 包名 com.next.service → 对应磁盘路径 com/next/service/
package com.next.service;

// import（导入）：告诉编译器"我要用别的包里的类"，不写 import 就得写全名 com.google.common.collect.Lists
// Lists（列表工具）：Guava 的工具类，Lists.partition(list, size) = 把一个大 List 按每 size 个一组切成多个小 List
import com.google.common.collect.Lists;
// TrainSeat（座位 Model）：对应 train_seat 表的一条记录
import com.next.model.TrainSeat;
// TrainSeatMapper（座位表 Mapper）：seatDao 包下的数据访问接口
import com.next.seatDao.TrainSeatMapper;
// @Service（服务层注解）：Spring 提供的注解（Annotation），标记在类上，告诉 Spring "这个类交给你管理，帮我自动 new"
import org.springframework.stereotype.Service;
// @Transactional（事务注解）：Spring 提供的注解，标记在方法上，让这个方法在数据库事务中执行
import org.springframework.transaction.annotation.Transactional;

// @Resource（资源注入）：Java 标准注解（javax 包），标记在字段上，Spring 会自动从容器里找一个匹配的 Bean 赋值给这个字段
//    相当于帮你写了 trainSeatMapper = new TrainSeatMapper()，但由 Spring 控制对象的生命周期
import javax.annotation.Resource;
// List（有序列表）：Java 集合框架的接口，ArrayList 和 LinkedList 都实现了它
//    List<TrainSeat> 读作"装着 TrainSeat 对象的 List"——尖括号里是泛型（Generics），限定 List 里只能装什么类型
import java.util.List;

/**
 * 事务 Service（Transaction = 事务 = 一组要么全成功要么全失败的数据库操作）
 *
 * 事务是什么？
 *   比如"扣库存 + 生成订单 + 扣款"三步操作，如果第三步失败了，
 *   前两步已经执行的操作必须撤销（回滚），否则库存扣了钱没扣，数据就乱了。
 *   事务就是保证这三步绑定在一起——任何一步失败，前面全撤回。
 */
@Service                        // @Service：声明这个类是 Service Bean，Spring 启动时扫描到它 → 自动 new 一个实例放进容器
public class TransactionService {   // public class：public = 任何地方都能访问这个类；class = 定义一个类

    /**
     * 座位 Mapper——seatDao 包下，负责 train_seat 表的批量操作
     *
     * @Resource 语法解释：
     *   这是一个"注解"（Annotation），不是普通代码。可以理解为贴在字段上的标签，
     *   Spring 看到这个标签后，在它自己的容器里找到一个类型匹配的 Bean，用反射把这个字段赋值。
     *   整个过程不在我们的代码里出现 new TrainSeatMapper()，由 Spring 在幕后完成。
     *
     * private（私有）：只有这个类自己能用，外部调不了，保护数据安全
     */
    @Resource
    private TrainSeatMapper trainSeatMapper;   // 声明一个字段：类型是 TrainSeatMapper，变量名叫 trainSeatMapper

    /**
     * 批量插入座位（分批 + 并行流加速）
     *
     * 方法签名逐词解释：
     *   @Transactional      → 注解：这个方法在事务里运行，抛异常就自动回滚
     *   public              → 访问修饰符：谁都能调这个方法
     *   void                → 返回值类型：void = 没有返回值，方法干完活就结束
     *   batchInsert         → 方法名（驼峰命名：首字母小写，后面每个单词首字母大写）
     *   (List<TrainSeat> list) → 参数列表：接收一个装着 TrainSeat 对象的 List，参数名叫 list
     *
     * @Transactional 语法细节：
     *   rollbackFor = Exception.class
     *     rollbackFor 是 @Transactional 的一个属性（Attribute），不是方法参数
     *     注解属性的写法：属性名 = 值，多个属性用逗号隔开
     *     Exception.class = Exception 这个类的字面量（Class Literal），
     *     类似于每种类型都有一个"说明书"对象，写作 类名.class
     *     含义：遇到任何 Exception（包括检查型异常）都回滚，不只是 RuntimeException
     *
     * @param list  待插入的座位列表（可能几百到几千条）
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchInsert(List<TrainSeat> list) {

        // ========== 第①步：分片 ==========
        // Lists.partition(list, 1000) 语法拆解：
        //   Lists           → Guava 提供的工具类（全是 static 静态方法，不用 new）
        //   .partition()    → Lists 的静态方法，partition 中文意思是"切分/分区"
        //   (list, 1000)    → 第一个参数：要被切的大 List；第二个参数：每个小 List 的最大长度
        //   返回值类型        → List<List<TrainSeat>>，读作"装着 List<TrainSeat> 的 List"
        //                      即外层 List 的每个元素，本身又是一个 List<TrainSeat>
        //
        // 举例：list 有 2500 条数据 → 返回一个包含 3 个元素的 List：
        //   trainTicketPartitionList.get(0) → 子 List，1000 条
        //   trainTicketPartitionList.get(1) → 子 List，1000 条
        //   trainTicketPartitionList.get(2) → 子 List，500 条（最后一批不满 1000）
        List<List<TrainSeat>> trainTicketPartitionList = Lists.partition(list, 1000);
        // 变量声明语法：
        //   List<List<TrainSeat>>    → 类型：嵌套泛型，读作"装着 List<TrainSeat> 的 List"
        //   trainTicketPartitionList → 变量名（驼峰命名）
        //   =                        → 赋值运算符：把右边的结果赋给左边的变量
        //   Lists.partition(...)     → 调用静态方法，拿到切分后的结果
        //   ;                        → 分号：Java 语句必须以分号结束

        // ========== 第②步：并行流遍历 + 批量插入 ==========
        // 这一行是链式调用（点号一路点下去），逐段拆解：
        //
        // trainTicketPartitionList   → 上面切好的子 List 的集合
        //
        // .parallelStream() 语法拆解：
        //   Stream（流）     → Java 8 引入的处理集合的高级工具，像流水线一样依次加工数据
        //   普通 stream()    → 单线程顺序处理（一个接一个，串行）
        //   parallelStream() → 多线程并发处理（几个子 List 同时插入，并行）
        //                       底层用 ForkJoinPool（分支合并线程池），自动分配线程数
        //   为什么用并行流？    → 批量插入是 IO 密集操作，多线程并发插入比单线程快好几倍
        //
        // .forEach(...) 语法拆解：
        //   forEach → 终止操作（Terminal Operation），遍历流中每个元素，对每个元素执行括号里的代码
        //             流的特点是"不调终止操作就不干活"——前面的 parallelStream() 只是准备，forEach 才真正触发执行
        //
        // partitionList -> { ... } 语法拆解：
        //   这是 Lambda 表达式（Lambda Expression），Java 8 引入的语法糖
        //   本质是一个匿名函数——不需要单独写一个类/方法，直接把"输入→处理逻辑"写在一行
        //
        //   Lambda 语法公式：(参数) -> { 函数体 }
        //     partitionList            → 参数名（forEach 遍历时，每个元素会传给这个参数）
        //                               forEach 自动推断类型，等价于 TrainSeat 子 List
        //     ->                       → 箭头操作符（Arrow Operator），读作"来执行"
        //     { ... }                  → 函数体（Lambda Body），对参数做什么操作
        //     如果函数体只有一条语句可以省略 { }，直接写 partitionList -> doSomething()
        //
        //   不用 Lambda 的传统写法对比（匿名内部类）：
        //     trainTicketPartitionList.parallelStream().forEach(
        //         new Consumer<List<TrainSeat>>() {        ← 匿名内部类，实现 Consumer 接口
        //             @Override
        //             public void accept(List<TrainSeat> partitionList) {
        //                 trainSeatMapper.batchInsert(partitionList);
        //             }
        //         }
        //     );
        //   可以看到 Lambda 把上面 6 行压缩成了 1 行，省掉了类名、方法名、泛型声明等样板代码
        //
        trainTicketPartitionList.parallelStream().forEach(partitionList -> {
            // trainSeatMapper.batchInsert(partitionList)
            //   调 Mapper 的 batchInsert 方法，把当前子 List 的座位一次性插入数据库
            //   每个子 List 在各自的线程里执行，互不干扰
            trainSeatMapper.batchInsert(partitionList);
        });

    }   // 方法体结束大括号

}   // 类体结束大括号（Java 用大括号 { } 包裹代码块，类体和方法体各有一套大括号）
