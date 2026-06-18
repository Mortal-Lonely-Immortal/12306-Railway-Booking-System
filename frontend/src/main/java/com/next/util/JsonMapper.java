package com.next.util;

// @JsonInclude（JSON 包含策略）：Jackson 2.x 注解，控制序列化时哪些字段要输出
import com.fasterxml.jackson.annotation.JsonInclude;
// TypeReference（类型引用）：Jackson 2.x 的泛型令牌，解决 Java 泛型擦除问题
//   比如把 JSON 字符串反序列化成 List<User> 时，必须传 new TypeReference<List<User>>(){}，
//   否则 Jackson 不知道容器里该装什么类型的元素
import com.fasterxml.jackson.core.type.TypeReference;
// DeserializationFeature（反序列化特性）：Jackson 反序列化时的行为开关（JSON → 对象）
import com.fasterxml.jackson.databind.DeserializationFeature;
// ObjectMapper（对象映射器）：Jackson 核心类，负责 JSON 和 Java 对象的互相转换
//   相当于一套完整的序列化/反序列化引擎，全局只需要一个实例（线程安全）
import com.fasterxml.jackson.databind.ObjectMapper;
// SerializationFeature（序列化特性）：Jackson 序列化时的行为开关（对象 → JSON）
import com.fasterxml.jackson.databind.SerializationFeature;
// SimpleFilterProvider（简单过滤器提供者）：Jackson 序列化过滤器，配合 @JsonFilter 使用
//   可以动态控制输出哪些字段，不配 filter 时直接 setFailOnUnknownId(false) 忽略未匹配
import com.fasterxml.jackson.databind.ser.impl.SimpleFilterProvider;
// @Slf4j（日志门面注解）：Lombok 注解，给类注入一个 log 字段，等价于手写 LoggerFactory.getLogger(this.class)
import lombok.extern.slf4j.Slf4j;

/**
 * JSON 映射工具类（JsonMapper = JSON + Mapper = JSON ↔ Java 对象互转工具）
 *
 * 为什么需要这个工具类？
 *   后端和前端的交互基本都是 JSON（REST API 的通用数据格式），JDK 本身没有 JSON 解析能力，
 *   所以用 Jackson（业界最流行的 JSON 处理库）来把 Java 对象转成 JSON 字符串、或者反过来。
 *   这个工具类把 Jackson 的 ObjectMapper 封了一层，屏蔽了异常处理细节，调用方只管传对象即可。
 *
 * 两个核心方法（obj2String / string2Obj，对称命名，一看就懂方向）：
 *   obj2String(对象)   → String（JSON 字符串） — Java 对象 → 前端 JSON 响应
 *   string2Obj(字符串) → T（泛型对象）        — 前端 JSON 请求 → Java 对象
 *
 * static 代码块的作用：
 *   类加载时一次性配好 ObjectMapper 的行为规则（忽略未知字段、不报空 Bean 错、只输出非空字段），
 *   之后 obj2String / string2Obj 用同一套规则，不会每次调用都重新配置。
 */
@Slf4j
public class JsonMapper {

    /**
     * ObjectMapper（对象映射器）— 静态常量，全局共用一个实例
     *
     * 为什么用 static（静态字段）？
     *   ObjectMapper 是线程安全的，创建开销大（内部要建很多序列化/反序列化缓存），
     *   没必要每次都 new 一个。全局一个实例反复用，性能最好。
     */
    private static ObjectMapper objectMapper = new ObjectMapper();

    // static 代码块（静态初始化块）：类加载时执行一次，给上面的 objectMapper 设全局规则
    static {
        // disable = 禁用（关闭某个特性）
        // FAIL_ON_UNKNOWN_PROPERTIES（遇到未知属性时报错）→ 禁掉
        //   场景：前端多传了字段（如传了 createTime），后端不认识的直接忽略，不要因为这个炸掉整个请求
        objectMapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

        // FAIL_ON_EMPTY_BEANS（空对象序列化时报错）→ 禁掉
        //   场景：一个没有 getter 的纯数据类想转 JSON，Jackson 默认认为没有属性可输出就报错，禁掉就不报错了
        objectMapper.disable(SerializationFeature.FAIL_ON_EMPTY_BEANS);

        // setFilterProvider（设置过滤器提供者）— 配合 @JsonFilter 动态筛选字段
        // setFailOnUnknownId(false)：JSON 里引用了不存在的 filter ID 时不要炸，直接忽略
        objectMapper.setFilterProvider(new SimpleFilterProvider().setFailOnUnknownId(false));

        // setSerializationInclusion（序列化包含策略）
        // NON_EMPTY = 非空才输出：字段值为 null、空串、空集合时，JSON 里不显示这个 key
        //   比如 {name:"北京", remark:""} → 输出 {"name":"北京"}，remark 被省略了，省带宽
        objectMapper.setSerializationInclusion(JsonInclude.Include.NON_EMPTY);
    }

    /**
     * 对象转 JSON 字符串（obj = Object 对象，2 = to 的谐音简写，String = 目标类型字符串）
     *
     * <T> String 是什么语法？
     *   <T> 是泛型方法声明——"方法签名前面的 <T> 告诉编译器：我这个方法里用到的 T 是类型参数，
     *   不是某个具体的类名"。调用时 Java 自动从入参类型推导出 T 是什么。
     *   比如传一个 User 对象进来 → T 就是 User → 不用写 return 时强转。
     *
     * 逻辑分支：
     *   传 null → 返回 null（防御性编程，不抛异常）
     *   传的已经是 String → 直接返回（不用再序列化了）
     *   传普通对象 → objectMapper.writeValueAsString() 序列化成 JSON 字符串
     *
     * @param src  source（源对象），任意类型的 Java 对象
     * @param <T>  泛型类型参数（T = Type 的简写），编译时自动推导
     * @return     JSON 字符串，异常时返回 null
     */
    public static <T> String obj2String(T src) {
        if (src == null) {                             // 空值守卫——传 null 不抛 NullPointerException，直接返回 null
            return null;
        }
        try {
            // instanceof（类型判断运算符）：检查对象是否是某个类型（或子类型）的实例
            // 已经就是 String 了，没必要再转 JSON——性能优化，少一次序列化开销
            return src instanceof String ? (String) src : objectMapper.writeValueAsString(src);
        } catch (Exception e) {                        // catch 住所有异常——JSON 序列化失败不影响主流程
            log.warn("parse object to String error", e); // warn 级别日志记录下来，运维排查时可查
            return null;
        }
    }

    /**
     * JSON 字符串转对象（String = 源类型字符串，2 = to，Obj = Object 目标对象）
     *
     * 为什么需要 TypeReference？
     *   Java 的泛型在编译后会擦除（List<User> 运行时只知道是 List，不知道元素是 User），
     *   Jackson 需要 TypeReference 在运行时保留完整的泛型信息，才能正确反序列化。
     *   用法：jsonMapper.string2Obj(jsonStr, new TypeReference<List<User>>(){});
     *
     * 逻辑分支：
     *   传 null 或 typeReference 为 null → 返回 null
     *   目标类型就是 String → 直接返回原字符串（不用反序列化）
     *   普通 JSON → objectMapper.readValue() 按 TypeReference 指定的类型反序列化
     *
     * @param src           source（源），JSON 字符串
     * @param typeReference 类型引用（泛型令牌），告诉 Jackson 要转成什么类型
     * @param <T>           泛型类型参数——返回值的类型和 TypeReference 指定的类型一致
     * @return              反序列化后的 Java 对象，异常时返回 null
     */
    public static <T> T string2Obj(String src, TypeReference<T> typeReference) {
        if (src == null || typeReference == null) {    // 双重守卫——两个入参任一个为 null 都不执行
            return null;
        }
        try {
            // getType() == String.class：目标就是 String 类型，直接返回原值，省一次反序列化
            // readValue(字符串, 类型引用)：Jackson 把 JSON 字符串按 TypeReference 指定的类型解析成 Java 对象
            return (T) (typeReference.getType() == String.class ? src : objectMapper.readValue(src, typeReference));
        } catch (Exception e) {
            // {} 占位符（SLF4J 参数化日志）：按顺序填充后面的参数值，比字符串拼接更高效
            log.warn("parse String to object exception, String:{}, TypeReference<T>:{}, error:{}", src, typeReference, e);
            return null;
        }
    }

}
