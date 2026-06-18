package com.next.util;

// Splitter（分割器）：Guava 提供的字符串切割工具，Splitter.on(",") = 用逗号当刀来切字符串
import com.google.common.base.Splitter;

// List（有序列表）：Java 集合框架的接口，有序、可重复的列表
import java.util.List;
// Collectors（收集器）：Stream 流的收尾工作，把处理完的元素重新装回集合
import java.util.stream.Collectors;

/**
 * 字符串工具类
 *
 * 存在的意义：项目里到处有"把逗号字符串转成数字列表"的需求，写一个方法大家共用，不反复粘贴代码。
 *
 * 什么时候会用到？
 *   前端批量操作传参：?ids=1001,1007,1015
 *   后端收到 "1001,1007,1015" → 调 splitToListLong → [1001L, 1007L, 1015L]
 *
 * Splitter 调用链，从左到右依次做：
 *   Splitter.on(",")           按逗号切开
 *          .trimResults()       每一段去掉首尾空格
 *          .omitEmptyStrings()  跳过空段，比如 "1,,3" 中间的 "" 扔掉
 *          .splitToList(str)    正式开切，返回 List<String>
 */
public class StringUtil {

    /**
     * 逗号分隔的字符串 → List&lt;Long&gt;
     *
     * 举例：
     *   输入 "1, 2, 3" → 返回 [1L, 2L, 3L]
     *
     * 两步走：
     *   第①步：用 Splitter 把字符串切碎成 List&lt;String&gt;，如 ["1", "2", "3"]
     *   第②步：用 Stream（流水线）把每个字符串挨个转成数字，收集回 List
     *
     * @param str  待切的字符串，如 "1,2,3"
     * @return     长整型列表，如 [1, 2, 3]
     */
    public static List<Long> splitToListLong(String str) {
        // 第①步：切字符串
        List<String> stringList = Splitter.on(",")     // 分隔符 = 逗号
            .trimResults()                             // 去每段首尾空格
            .omitEmptyStrings()                        // 扔掉空段
            .splitToList(str);                         // 正式切，产出 List<String>
        // 第②步：串行转数字
        return stringList.stream()                     // 打开流水线
            .map(item -> Long.parseLong(item))         // map（映射）：每个字符串 → Long.parseLong(..)转长整型
            .collect(Collectors.toList());             // collect（收集）：装回 List
    }

    /**
     * 逗号分隔的字符串 → List&lt;Integer&gt;
     *
     * 和上面 splitToListLong 逻辑一样，只是数字类型从 Long 换成 Integer
     *
     * 举例：
     *   输入 "1, 2, 3, 4, 5" → 返回 [1, 2, 3, 4, 5]
     *
     * @param str  待切的字符串
     * @return     整型列表
     */
    public static List<Integer> splitToListInt(String str) {
        List<String> stringList = Splitter.on(",")
            .trimResults()
            .omitEmptyStrings()
            .splitToList(str);
        return stringList.stream()
            .map(item -> Integer.parseInt(item))       // Integer.parseInt(字符串) → int
            .collect(Collectors.toList());
    }

}