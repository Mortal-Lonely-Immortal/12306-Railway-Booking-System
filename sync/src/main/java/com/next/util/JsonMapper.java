package com.next.util;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.ser.impl.SimpleFilterProvider;
import lombok.extern.slf4j.Slf4j;

/**
 * JSON 映射工具类（JsonMapper = JSON + Mapper = JSON ↔ Java 对象互转工具）
 *
 * <p><b>干什么的？</b><br>
 * 封装 Jackson ObjectMapper，对外提供 obj2String（对象→JSON 字符串）
 * 和 string2Obj（JSON 字符串→对象）两个方法。屏蔽 Jackson 的异常处理细节，
 * 调用方只管传对象即可，不用 try-catch。</p>
 *
 * <p><b>sync 模块为什么需要它？</b><br>
 * Canal 监听 binlog 拿到的数据是 Java 对象，写入 Redis 和 Elasticsearch 时需要
 * 序列化成 JSON 字符串传输。JsonMapper 就是拿来干这个的。</p>
 *
 * <p><b>static 代码块：</b>类加载时一次性配好 ObjectMapper 的全局规则——<br>
 *   忽略未知字段、不报空 Bean 错、只输出非空字段。之后所有调用共用同一套规则。</p>
 */
@Slf4j
public class JsonMapper {

    /**
     * ObjectMapper（对象映射器 = Jackson 核心引擎）
     *
     * <p>static final：全局一个实例，线程安全，反复复用。创建开销大（内部要建序列化缓存），
     * 没必要每次 new。</p>
     */
    private static ObjectMapper objectMapper = new ObjectMapper();

    static {
        // FAIL_ON_UNKNOWN_PROPERTIES：JSON 里有 Java 类不认识的字段时，忽略而不报错
        objectMapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

        // FAIL_ON_EMPTY_BEANS：没有 getter 的纯数据类序列化时不报错
        objectMapper.disable(SerializationFeature.FAIL_ON_EMPTY_BEANS);

        // setFailOnUnknownId(false)：JSON 里引用不存在的 filter ID 时忽略，不抛异常
        objectMapper.setFilterProvider(new SimpleFilterProvider().setFailOnUnknownId(false));

        // NON_EMPTY：字段为 null/空串/空集合时不输出到 JSON（省带宽）
        objectMapper.setSerializationInclusion(JsonInclude.Include.NON_EMPTY);
    }

    /**
     * 对象转 JSON 字符串（obj = Object 对象，2 = to 谐音，String = 目标类型）
     *
     * @param src  source（源对象），任意 Java 对象。传 null 返回 null。
     * @param <T>  泛型类型参数，编译时自动从入参推导
     * @return     JSON 字符串；src 为 null 返回 null；序列化异常返回 null（warn 日志记录）
     */
    public static <T> String obj2String(T src) {
        if (src == null) {
            return null;
        }
        try {
            return src instanceof String ? (String) src : objectMapper.writeValueAsString(src);
        } catch (Exception e) {
            log.warn("parse object to String error", e);
            return null;
        }
    }

    /**
     * JSON 字符串转对象（String = 源类型，2 = to，Obj = 目标）
     *
     * <p>为什么需要 {@link TypeReference}（类型引用 = 泛型令牌）？<br>
     * Java 泛型编译后擦除（List&lt;User&gt; 运行时只知 List 不知 User），
     * TypeReference 在运行时保留完整泛型信息，Jackson 据此正确反序列化。<br>
     * 用法：{@code string2Obj(jsonStr, new TypeReference<List<User>>(){})}</p>
     *
     * @param src           JSON 字符串
     * @param typeReference 类型引用（泛型令牌），告诉 Jackson 目标类型
     * @param <T>           返回值和 TypeReference 指定的泛型一致
     * @return              反序列化后的 Java 对象；src 或 typeReference 为 null 返回 null
     */
    public static <T> T string2Obj(String src, TypeReference<T> typeReference) {
        if (src == null || typeReference == null) {
            return null;
        }
        try {
            return (T) (typeReference.getType() == String.class ? src : objectMapper.readValue(src, typeReference));
        } catch (Exception e) {
            log.warn("parse String to object error, String:{}, TypeReference<T>:{}, error:{}", src, typeReference, e);
            return null;
        }
    }

}
