package com.next.util;

// @Slf4j：Lombok 注解，编译时自动生成一个叫 log 的日志对象（基于 SLF4J 日志框架），
//   代码里直接用 log.info()、log.warn()、log.error() 打印日志，不用手动创建 Logger
import lombok.extern.slf4j.Slf4j;
// DeserializationConfig.Feature：Jackson 反序列化（JSON→对象）的配置项
import org.codehaus.jackson.map.DeserializationConfig;
// ObjectMapper：Jackson 的核心类，负责 JSON ↔ Java 对象互转，相当于"翻译官"
import org.codehaus.jackson.map.ObjectMapper;
// SerializationConfig.Feature：Jackson 序列化（对象→JSON）的配置项
import org.codehaus.jackson.map.SerializationConfig;
// JsonSerialize.Inclusion：Jackson 序列化时"哪些字段才算有值应该输出"，如 NON_EMPTY=非空才输出
import org.codehaus.jackson.map.annotate.JsonSerialize;
// SimpleFilterProvider：Jackson 过滤器提供者，控制序列化时哪些字段要过滤（本项目设了不报错模式）
import org.codehaus.jackson.map.ser.impl.SimpleFilterProvider;
// TypeReference：Jackson 的类型引用，用于带泛型的反序列化。
//   反序列化 List<User> 时，Java 泛型在运行时会擦除（变回 List），
//   TypeReference 保留了完整类型信息，让 Jackson 知道要转成 List<User> 而不是 List<Map>
import org.codehaus.jackson.type.TypeReference;

/**
 * JSON 工具类（基于 Jackson）
 *
 * 为什么需要这个工具类？
 *   Jackson 的原生 API 步骤繁琐，每次转 JSON 都要写 try/catch。
 *   这个类把对象→JSON、JSON→对象包装成两行静态方法，全局一处配置，到处调用。
 *
 * 具体怎么调用——两个例子：
 *
 *   ① 对象 → JSON 字符串（返回给前端或存 Redis 用）：
 *     PageResult<TrainSeat> result = 查数据库得到分页结果;
 *     String json = JsonMapper.obj2String(result);
 *     // json = "{\"list\":[{\"seatNo\":1,\"carriage\":3},...],\"total\":568}"
 *
 *   ② JSON 字符串 → 对象（从 Redis 取出来还原成 Java 对象）：
 *     String json = redis.get("seat:1007");  // 从 Redis 取出 JSON 字符串
 *     List<TrainSeat> seats = JsonMapper.string2Obj(json,
 *         new TypeReference<List<TrainSeat>>() {});  // 告诉 Jackson 要转成"装着 TrainSeat 的 List"
 *     // seats.get(0).getSeatNo() → 1
 *
 * static 代码块里的配置含义：
 *   1. FAIL_ON_UNKNOWN_PROPERTIES = false → JSON 里有未知字段时不报错（如前端多传了字段，忽略就好）
 *   2. FAIL_ON_EMPTY_BEANS = false → 空对象序列化时不报错
 *   3. setFailOnUnknownId(false) → 过滤器里遇到未知 ID 不报错
 *   4. NON_EMPTY → 字段为 null 或空字符串 "" 或空集合时，不输出到 JSON 中（省流量）
 */
@Slf4j
public class JsonMapper {

    /** Jackson 核心对象（线程安全），全局共用一个实例，避免反复 new 浪费内存 */
    private static ObjectMapper objectMapper = new ObjectMapper();

    /**
     * static 代码块：类加载时执行一次，给 objectMapper 设全局配置
     * 后面所有调用 obj2String / string2Obj 都共用这个配置
     */
    static {
        // 反序列化配置.特征.未知属性报错（JSON 里有不认识的字段时抛异常）→ 关掉，不认识的字段直接忽略
        objectMapper.disable(DeserializationConfig.Feature.FAIL_ON_UNKNOWN_PROPERTIES);
        // 序列化配置.特征.空Bean报错（序列化一个所有字段都为空的空对象时抛异常）→ 关掉，不报错
        objectMapper.configure(SerializationConfig.Feature.FAIL_ON_EMPTY_BEANS, false);
        // 简单过滤器提供者 → 设置未知过滤器ID不报错
        objectMapper.setFilters(new SimpleFilterProvider().setFailOnUnknownId(false));
        // 序列化包含规则.非空才输出（字段为 null、""、空集合时不出现到 JSON 里，省流量）
        objectMapper.setSerializationInclusion(JsonSerialize.Inclusion.NON_EMPTY);
    }

    /**
     * 对象 → JSON 字符串（序列化 = 把内存中的 Java 对象转成文本格式的 JSON）
     *
     * @param src  任意类型的对象（如 TrainSeat 对象、PageResult 对象）
     * @return     JSON 字符串，失败返回 null
     *
     * 例：obj2String(pageResult) → "{\"list\":[...],\"total\":568}"
     *
     * 判断 src instanceof String 的原因：
     *   如果 src 已经是字符串了，就直接返回，不用再序列化一次。
     *   否则 Jackson 会把 "hello" 序列化成 "\"hello\""（加了双引号），多余。
     */
    public static <T> String obj2String(T src) {
        if (src == null) {
            return null;
        }
        try {
            // 已经是字符串 → 直接返回；其他类型 → Jackson 转 JSON
            return src instanceof String ? (String) src : objectMapper.writeValueAsString(src);
        } catch (Exception e) {
            log.warn("parse object to String exception, error:{}", e);
            return null;
        }
    }

    /**
     * JSON 字符串 → 对象（反序列化 = 把文本 JSON 解析成 Java 对象）
     *
     * @param src           JSON 字符串
     * @param typeReference  目标类型引用（带泛型信息的 TypeReference，如 new TypeReference<List<TrainSeat>>() {}）
     * @return               解析出的对象，失败返回 null
     *
     * 为什么用 TypeReference 而不是 Class？
     *   Class 无法表达泛型。比如要转 List<TrainSeat>：
     *     Class<List> clazz = List.class → Jackson 只知道是 List，不知道元素是 TrainSeat
     *     new TypeReference<List<TrainSeat>>() {} → Jackson 知道是"装着 TrainSeat 的 List"
     *
     * 例：string2Obj(jsonStr, new TypeReference<List<TrainSeat>>() {}) → List<TrainSeat>
     */
    public static <T> T string2Obj(String src, TypeReference<T> typeReference) {
        if (src == null || typeReference == null) {
            return null;
        }
        try {
            // 如果目标类型就是 String，不用反序列化直接返回
            // typeReference.getType() 返回的是 java.lang.reflect.Type 对象
            // .equals(String.class) 判断是不是 "要转成 String 类型"
            return (T) (typeReference.getType().equals(String.class)
                ? src
                : objectMapper.readValue(src, typeReference));
        } catch (Exception e) {
            log.warn("parse String to Object exception, String:{}, TypeReference<T>:{}, error:{}",
                src, typeReference.getType(), e);
            return null;
        }
    }

}
