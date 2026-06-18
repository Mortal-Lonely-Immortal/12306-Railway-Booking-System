package com.next.beans;

// @Getter：Lombok 注解（编译时自动生成代码的工具），给字段自动生成 public 的 getXxx() 方法，不用手写样板代码
import lombok.Getter;
// @Setter：Lombok 注解，给字段自动生成 public 的 setXxx() 方法
import lombok.Setter;

// @Min：JSR-303 Bean Validation 注解（Java 官方参数校验标准），限制数字的最小值
//   value = 1 表示最小值是 1，message 是校验失败时的提示文字
//   配合 Controller 方法参数上的 @Valid 注解一起生效，请求进来时自动校验
import javax.validation.constraints.Min;

/**
 * 分页查询请求参数
 *
 * 作用：前端发起分页查询时，把"第几页、每页几条"封装成这个对象传进来。
 * 所有需要分页的查询接口（车次列表、订单列表等）都统一用这个类，不用每个接口各写一套。
 *
 * offset 的计算：
 *   MySQL 分页用 "LIMIT offset, pageSize"，offset 是"跳过前面多少条"
 *   pageNo=1, pageSize=10 → offset=0   (第1页，跳过0条）
 *   pageNo=2, pageSize=10 → offset=10  (第2页，跳过前10条）
 *   pageNo=3, pageSize=10 → offset=20  (第3页，跳过前20条）
 *
 * 为什么 offset 只提供 getter 不提供 setter？
 *   offset 是由 pageNo 和 pageSize 计算出来的派生值（由其他字段算出来的值），不应由调用方随意设值。
 *   如果暴露 setter，调用方可能设一个和 pageNo×pageSize 不一致的 offset，导致数据错乱。
 *   只暴露 getter，每次取值都动态算，保证 offset 永远和 pageNo、pageSize 一致。
 */
public class PageQuery {

    /** 页码（第几页），从 1 开始，默认第 1 页
     *  @Min 校验：不允许传 0 或负数，最小值为 1 */
    @Getter                  // 自动生成 getPageNo()
    @Setter                  // 自动生成 setPageNo(int)
    @Min(value = 1, message = "当前页码不合法")
    private int pageNo = 1;

    /** 每页展示的记录条数，默认 10 条
     *  @Min 校验：每页至少 1 条，不允许传 0 */
    @Getter                  // 自动生成 getPageSize()
    @Setter                  // 自动生成 setPageSize(int)
    @Min(value = 1, message = "每页展示数量不合法")
    private int pageSize = 10;

    /** 偏移量（SQL LIMIT 的第一个参数）——由 pageNo 和 pageSize 计算，不存数据库，不直接设值 */
    @Setter                  // 自动生成 setOffset(int)
    private int offset;

    /**
     * 计算分页偏移量
     *
     * 公式：(pageNo - 1) × pageSize
     *   例：pageNo=1, pageSize=10 → (1-1)×10 = 0  （第1页从第0条开始）
     *   例：pageNo=3, pageSize=20 → (3-1)×20 = 40 （第3页从第40条开始）
     *
     * MyBatis 动态 SQL 中直接读 #{offset} 传给 SQL 的 LIMIT #{offset}, #{pageSize}
     *
     * @return 偏移量，即前面跳过多少条记录
     */
    public int getOffset() {
        return (pageNo - 1) * pageSize;
    }

}
