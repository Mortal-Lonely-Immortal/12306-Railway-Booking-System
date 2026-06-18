package com.next.util;

// Splitter（分割器）：Guava 提供的字符串切割工具，比 String.split() 更直观，还能自动去空格、跳过空串
import com.google.common.base.Splitter;

// List（列表）：有顺序、可重复的集合，ArrayList 是最常用的实现
import java.util.List;
// stream（流）：Java 8 的函数式流水线，把集合变成流，链式处理数据
// Collectors（收集器）：把流处理完的结果收回来，Collectors.toList() = 装进一个 List
import java.util.stream.Collectors;

/**
 * 字符串工具类（String = 字符串，Util = 工具）
 *
 * 目前两个方法做的事是一样的——把 "1,2,3" 这种逗号分隔的字符串切成数字列表，
 * 一个返回 Long 列表，一个返回 Integer 列表。
 */
public class StringUtil {

    /**
     * 把逗号分隔的字符串切成 Long 列表
     *
     * 语法拆解：
     *   Splitter.on(",")                          → 告诉分割器"用逗号切"
     *        .trimResults()                        → 切出来的每段去首尾空格（trim = 修剪，Results = 结果）
     *        .omitEmptyStrings()                   → 空串直接跳过不加入结果（omit = 省略，Empty = 空的，Strings = 字符串）
     *        .splitToList(str)                     → 切完返回 List&lt;String&gt;
     *   stringList.stream()                        → 把 List 转成流（stream = 流），进入流水线模式
     *        .map(item -&gt; Long.parseLong(item))    → map = 映射/转换，每你个元素执行 Long.parseLong 转成数字
     *        .collect(Collectors.toList())         → collect = 收集，Collectors.toList() = 把流里处理完的元素装进一个新的 List
     *
     * 示例：splitToListLong("1, 2, ,3 ") → [1, 2, 3]（去空格、跳过空串、转 Long）
     *
     * @param str  逗号分隔的字符串，如 "1,2,3"
     * @return     List&lt;Long&gt;（Long 类型的列表），泛型 Long 必须是包装类，不能写基本类型 long
     */
    public static List<Long> splitToListLong(String str) {
        List<String> stringList = Splitter.on(",").trimResults().omitEmptyStrings().splitToList(str);
        // stringList.stream()：把字符串列表变成流
        // .map(Long::parseLong)：方法引用写法，等价于 item -> Long.parseLong(item)，把每个 String 转成 Long
        // .collect(Collectors.toList())：把转换后的 Long 收集到一个新的 List 里
        return stringList.stream().map(Long::parseLong).collect(Collectors.toList());
    }

    /**
     * 把逗号分隔的字符串切成 Integer 列表
     *
     * 语法和上面的 splitToListLong 完全一样，唯一区别：
     *   Long.parseLong(item)   → 返回基本类型 long，自动装箱（autoboxing = 自动装箱）成 Long
     *   Integer.parseInt(item) → 返回基本类型 int，自动装箱成 Integer
     *
     * 自动装箱：Java 编译器自动把基本类型（int/long）包成对应的包装类（Integer/Long），
     * 因为集合（List/Set/Map）只能装对象，不能装基本类型。
     *
     * @param str  逗号分隔的字符串，如 "3,5,8"
     * @return     List&lt;Integer&gt;（Integer 类型的列表）
     */
    public static List<Integer> splitToListInt(String str) {
        List<String> stringList = Splitter.on(",").trimResults().omitEmptyStrings().splitToList(str);
        return stringList.stream().map(Integer::parseInt).collect(Collectors.toList());
    }

}
