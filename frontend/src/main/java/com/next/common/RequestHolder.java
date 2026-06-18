package com.next.common;

// TrainUser（用户模型）：common 模块的共享实体，存登录用户信息
import com.next.model.TrainUser;

/**
 * 请求上下文持有者（Request = 请求，Holder = 持有者/容器）
 *
 * 干什么的？
 *   登录过滤器把当前用户存进来，后续同一请求链路里的 Service、Controller 等任何代码
 *   都能通过 RequestHolder.get() 拿到当前登录用户，不用层层传参。
 *
 * 原理：ThreadLocal（线程局部变量）
 *   ThreadLocal 就是一个 Map<线程ID, 值>，每个线程有自己的独立副本，互不干扰。
 *   set(user) = 把 user 绑到当前线程上
 *   get()     = 从当前线程取之前绑的 user
 *   remove()  = 清理，防止内存泄漏（线程回池后数据还在）
 *
 * 生命周期：
 *   请求进来 → LoginFilter.doFilter() → RequestHolder.add(user)
 *   请求处理 → Controller/Service 任意处调 RequestHolder.get()
 *   请求结束 → LoginFilter 或拦截器调 RequestHolder.remove() 清理
 *
 * 怎么用：
 *   RequestHolder.add(trainUser);           // 请求入口存
 *   TrainUser user = RequestHolder.get();   // 任何地方取
 *   RequestHolder.remove();                 // 请求结束时清
 */
public class RequestHolder {

    /**
     * ThreadLocal（线程局部变量）：Java 提供的线程隔离容器
     *
     * 语法：ThreadLocal<TrainUser> = 泛型指定这个 ThreadLocal 装的是 TrainUser 类型
     *
     * 关键特性：同一个 ThreadLocal 对象，不同线程 get() 拿到的是各自 set() 的值，
     *   天然线程安全，不需要加锁。就像银行保险柜——每个人拿自己的钥匙只能开自己的柜子。
     *
     * static final：全局一个 ThreadLocal 实例，所有请求线程共用这个对象作为存取入口，
     *   但内部存储是每个线程独立的。
     */
    private static final ThreadLocal<TrainUser> userHolder = new ThreadLocal<>();

    /**
     * 把当前用户绑到当前线程（请求入口调用）
     * @param user  登录用户对象
     */
    public static void add(TrainUser user) {
        userHolder.set(user);          // ThreadLocal.set() — 绑到当前线程
    }

    /**
     * 从当前线程取出用户（请求处理过程中任意位置调用）
     * @return  当前登录用户，未登录时返回 null
     */
    public static TrainUser get() {
        return userHolder.get();       // ThreadLocal.get() — 从当前线程取
    }

    public static TrainUser getCurrentUser() {
        return userHolder.get();       // 别名方法，语义更明确
    }

    /**
     * 清理当前线程的数据（请求结束时调用）
     * 为什么必须 remove？线程用完回线程池，不清理的话下次复用该线程时还能 get 到旧数据——串号了
     */
    public static void remove() {
        userHolder.remove();           // ThreadLocal.remove() — 删掉当前线程的副本
    }
}
