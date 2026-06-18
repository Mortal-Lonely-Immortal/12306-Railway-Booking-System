package com.next.util;

// Preconditions（前置条件检查器）：Guava 的工具，checkNotNull(x) = 如果 x 是 null 直接抛异常，不往下执行
import com.google.common.base.Preconditions;
// Lists（列表工具）：Guava 的 List 工具，Lists.asList(a, b) = 把 a 和 b 数组合并成一个 List
import com.google.common.collect.Lists;
// Maps（Map工具）：Guava 的 Map 工具，Maps.newLinkedHashMap() = new 一个能记住插入顺序的 HashMap
import com.google.common.collect.Maps;
// ParamException（参数异常）：自己写的异常类，校验失败后用来装错误信息往外抛
import com.next.exception.ParamException;
// MapUtils（Map工具）：Apache Commons 提供的 Map 判断工具，isNotEmpty(m) = m 不是 null 也不是空 Map 返回 true
import org.apache.commons.collections.MapUtils;

// ConstraintViolation（约束违规对象）：校验框架产出的结果，一条 ConstraintViolation = "哪个字段 + 违反了什么规则 + 错误提示"
import javax.validation.ConstraintViolation;
// Validation（校验入口）：JSR-303 校验框架的大门，buildDefaultValidatorFactory() = 造一个校验器工厂出来
import javax.validation.Validation;
// Validator（校验器）：真正干活的对象，validator.validate(对象) = 扫描对象上的 @Min @NotNull 等注解，逐一检查
import javax.validation.Validator;
// ValidatorFactory（校验器工厂）：生产 Validator 的工厂，全局只建一次
import javax.validation.ValidatorFactory;
import java.util.Collection;     // 集合（Collection）= List 和 Set 共用的上层接口
import java.util.Collections;    // 集合工具类，Collections.emptyMap() = 返回一个啥也没有的只读空 Map
import java.util.Iterator;       // 迭代器（Iterator）= 遍历集合用的游标，hasNext() 问还有没有下一条，next() 取出下一条
import java.util.LinkedHashMap;  // 有序HashMap（LinkedHashMap）= 放进去的顺序就是取出来的顺序
import java.util.Map;            // Map（字典）= 钥匙→值 的配对表
import java.util.Set;            // Set（集合）= 不能重复的集合

/**
 * Bean 校验工具（校验 = 拿注解上的规则去检查对象的字段值合不合法）
 *
 * 一条校验怎么触发：
 *   写代码时在字段上加 @Min(1) → 运行时调 BeanValidator.check(对象)
 *   → 框架挨个字段查 → 不通过就把错误装进 Map → 抛异常
 *
 * 具体调用：
 *   // 1. 最常用——校验一个对象，不通过就抛异常
 *   BeanValidator.check(pageQuery);
 *   // 内部走：check → validateObject → 只一个对象 → validate → return 错误Map 或 空Map
 *
 *   // 2. 只校验，拿结果自己处理（不抛异常）
 *   Map<String, String> errors = BeanValidator.validateObject(trainSeat);
 *   if (errors 不为空) { 自己处理... }
 *
 *   // 3. 直接校验单个对象拿结果
 *   Map<String, String> errors = BeanValidator.validate(pageQuery);
 */
public class BeanValidator {

    /** 校验器工厂（全局一个，类加载时建好，后面一直复用） */
    private static ValidatorFactory validatorFactory = Validation.buildDefaultValidatorFactory();

    /**
     * 校验单个对象，扫它字段上所有校验注解，返回不通过的字段和错误消息
     *
     * 参数：
     *   T t          → 要挨个字段检查的对象，T 是泛型（任何类型），变量名 t
     *   Class... groups → 校验分组，不传 = 所有注解全查。传了 = 只查属指定分组的注解。本项目基本不传。
     *
     * 返回值：
     *   全部通过 → Collections.emptyMap()  （一个空的不可变Map）
     *   有错误   → {"pageNo": "当前页码不合法", "pageSize": "每页展示数量不合法"}
     *
     * 比如传进来的对象是 PageQuery，它的 pageNo 字段上有 @Min(value=1)，
     * 如果 pageNo=0 就触发校验 → Set 里会有一条 ConstraintViolation
     *   → getPropertyPath() = "pageNo"
     *   → getMessage()      = "当前页码不合法"
     */
    public static <T> Map<String, String> validate(T t, Class... groups) {
        // 第①步：从工厂拿一个校验器
        Validator validator = validatorFactory.getValidator();
        // 第②步：执行校验（扫对象上所有注解），返回违规集合 Set<ConstraintViolation>
        Set validateResult = validator.validate(t, groups);

        // 第③步：违规集合是空的 → 全通过
        if (validateResult.isEmpty()) {
            return Collections.emptyMap();
        } else {
            // 第④步：有违规项 → 遍历，把"字段名→错误消息"装进 Map
            LinkedHashMap errors = Maps.newLinkedHashMap();        // 有序Map，先检查出的错误排前面
            Iterator iterator = validateResult.iterator();         // 拿到遍历违规集合用的迭代器
            while (iterator.hasNext()) {                           // 还有下一条违规记录
                ConstraintViolation violation = (ConstraintViolation) iterator.next();  // 取出一条违规
                // violation.getPropertyPath() → 哪个字段（如 "pageNo"）
                // violation.getMessage()      → 错误提示（如 "当前页码不合法"）
                errors.put(violation.getPropertyPath().toString(), violation.getMessage());
            }
            return errors;  // {"pageNo":"当前页码不合法"}
        }
    }

    /**
     * 校验一个集合（如 List<PageQuery>），对集合里每个对象挨个调 validate，
     * 遇到第一个有错误的对象就立即返回，后面不查
     *
     * @param collection  要校验的一堆对象
     * @return            第一个出错对象的错误 Map，全部通过返回空 Map
     */
    public static Map<String, String> validateList(Collection<?> collection) {
        // Guava 非空断言：collection 为 null 就直接抛 NullPointerException，不继续执行
        Preconditions.checkNotNull(collection);
        Iterator iterator = collection.iterator();
        Map errors;

        do {
            // 迭代器走到头了还没错 → 所有对象都通过了
            if (!iterator.hasNext()) {
                return Collections.emptyMap();
            }
            Object object = iterator.next();              // 取集合里的下一个对象
            errors = validate(object, new Class[0]);      // 校验它，new Class[0] = 空的分组数组 = 不做分组过滤
        } while (errors.isEmpty());                       // errors 为空 → 这个对象通过了，继续下个

        return errors;  // 走到这说明某个对象校验不通过，直接返回它的错误信息
    }

    /**
     * 校验零个或多个对象，返回第一个出错的错误 Map
     *
     * @param first    第一个对象（必须传，保证至少校验一个）
     * @param objects  后面零到多个对象（可变参数 Object... = 可以不传、传一个、传多个）
     * @return         第一个出错对象的错误 Map，全部通过返回空 Map
     *
     * 为什么分两个参数 first + objects，而不是只写 Object... objects？
     *   只写 Object... 的话，调用方可以不传任何参数 → 没东西可校验 → 方法没意义
     *   写 first 强制至少传一个，objects 当后续的"可选项"
     */
    public static Map<String, String> validateObject(Object first, Object... objects) {
        if (objects != null && objects.length > 0) {
            // e.g. validateObject(a, b, c) → Lists.asList(a, [b, c]) → [a, b, c]
            // 转成 List 后交给 validateList 统一遍历校验
            return validateList(Lists.asList(first, objects));
        } else {
            // 只传了一个对象 validateObject(a) → 直接校验它
            return validate(first, new Class[0]);
        }
    }

    /**
     * 校验入口——校验通过啥也不干，校验失败直接抛异常
     *
     * 使用：BeanValidator.check(需要校验的对象);
     * 结果：要么通过（代码继续往下走），要么抛 ParamException（里头装着 {"pageNo": "..."}）
     *
     * @param param  要校验的对象
     * @throws ParamException  校验不通过时抛，错误 Map.toString() 作为异常消息
     */
    public static void check(Object param) throws ParamException {
        Map<String, String> map = BeanValidator.validateObject(param);   // 先校验
        if (MapUtils.isNotEmpty(map)) {                                   // 有不通过的字段
            throw new ParamException(map.toString());                      // 抛异常（如 "{pageNo=当前页码不合法}"）
        }
    }

}