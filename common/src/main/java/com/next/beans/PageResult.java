package com.next.beans;

// Lists：Guava（Google 开源的 Java 工具库）提供的集合工具类，用法类似 JDK 的 java.util.Collections
//   Lists.newArrayList() → 等价于 new ArrayList<>()，但写法更短，且泛型可自动推导
import com.google.common.collect.Lists;
// @Builder：Lombok 注解，自动生成建造者模式（建造者模式：一种创建对象的写法，可以链式调用，一步步设值，最后 build() 产出对象）
//   例：PageResult.<TrainSeat>builder().list(seats).total(100).build();
import lombok.Builder;
// @Getter：Lombok 注解，编译时给所有字段自动生成 public 的 getXxx() 方法
import lombok.Getter;
// @Setter：Lombok 注解，编译时给所有字段自动生成 public 的 setXxx() 方法
import lombok.Setter;
// @ToString：Lombok 注解，编译时自动生成 toString() 方法，方便调试时打印对象内容
//   例：PageResult(list=[...], total=100)
import lombok.ToString;

// List：Java 集合框架的接口，有序可重复的列表（ArrayList 是其最常用的实现）
import java.util.List;

/**
 * 分页查询返回结果（泛型类）
 *
 * <T> 是什么？
 *   T 是泛型占位符（类型参数），调用时由调用方指定具体类型。
 *   比如查车次列表 → PageResult<TrainNumber>，T 就是 TrainNumber
 *       查订单列表 → PageResult<TrainOrder>，T 就是 TrainOrder
 *   不用泛型就得为每种类型写一个 PageResultForSeat、PageResultForOrder...
 *
 * 字段说明：
 *   list  当前页的数据（如当前页的 10 条座位记录）
 *   total 符合条件的总记录数（不是当前页 10 条，而是数据库里一共多少条）
 *
 * total 有什么用：
 *   网页上的翻页条要显示"总共 568 条，一共 57 页"这样的提示文字。
 *   前端拿 total ÷ pageSize = 总页数（向上取整）：568 ÷ 10 = 57 页。
 *
 * @Builder 怎么用——查完数据库后组装结果：
 *     PageResult<TrainSeat> result = PageResult.<TrainSeat>builder()
 *         .list(查出来的10条座位)     // 这一页的数据
 *         .total(568)               // 数据库里一共多少条（不是这一页的条数）
 *         .build();                 // 拼出最终对象
 */
@Getter                       // 生成 getList()、getTotal()
@Setter                       // 生成 setList(List)、setTotal(int)
@ToString                     // 生成 toString()
@Builder                      // 生成 builder() 静态方法 + 链式设值内部类
public class PageResult<T> {

    /** 当前页的数据列表，用 Guava 的 Lists.newArrayList() 初始化为空列表（避免返回 null，防止前端遍历时 NPE 空指针异常） */
    @Builder.Default
    private List<T> data = Lists.newArrayList();

    /** 符合条件的总记录数（不是当前页条数），0 表示无数据，前端据此渲染翻页组件 */
    private int total = 0;


}

