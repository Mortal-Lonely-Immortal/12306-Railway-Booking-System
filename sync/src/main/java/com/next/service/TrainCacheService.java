package com.next.service;

import lombok.extern.slf4j.Slf4j;               // @Slf4j（日志门面注解）：Lombok，编译时注入 log 变量
import org.springframework.stereotype.Service;    // @Service（服务层注解）：注册为 Spring Bean
import redis.clients.jedis.ShardedJedis;          // ShardedJedis（分片 Redis 客户端）：执行 set/get/hset/hincrBy
import redis.clients.jedis.ShardedJedisPool;      // ShardedJedisPool（分片 Redis 连接池）：管理 Jedis 连接，类同 HikariCP

import javax.annotation.Resource;                 // @Resource（资源注入注解）：JDK 标准注解，按名称注入 Bean

/**
 * Redis 缓存服务（Train = 火车票系统，Cache = 缓存，Service = 业务逻辑层）
 *
 * <p><b>干什么的？</b><br>
 * 封装 Jedis（Redis Java 客户端）的常用操作，提供 set / get / hset / hincrBy 四个方法。
 * 上层 Service 不直接碰 ShardedJedis，统一通过本类操作 Redis。</p>
 *
 * <p><b>sync 模块为什么需要 Redis？</b><br>
 * Canal 监听 binlog 拿到 MySQL 数据变更 → sync 服务同步更新 Redis 缓存。
 * 车次余票数量变化后，Redis 里的缓存要跟着刷新，否则前端查余票看到的是旧数据。</p>
 *
 * <p><b>为什么用 ShardedJedisPool（分片连接池）？</b><br>
 * 分布式场景下 Redis 数据分片存储，ShardedJedisPool 根据 key 做一致性 hash 自动路由到正确的 Redis 节点。
 * 和 HikariCP 同理——预建一批连接，用完归还，避免频繁建连/断连。</p>
 *
 * <p><b>每个方法的统一模式：</b><br>
 * shardedJedis = null → try 拿连接 → 执行 Redis 命令 → catch 记日志+抛异常 → finally 归还连接</p>
 */
@Service
@Slf4j
public class TrainCacheService {

    @Resource(name = "shardedJedisPool")              // 按 Bean 名称精准注入，连接池在 RedisConfig 里创建
    private ShardedJedisPool shardedJedisPool;         // Redis 分片连接池（全局唯一）

    private ShardedJedis instance() {                  // instance（实例）：从连接池借一个连接
        return shardedJedisPool.getResource();         // getResource() = 借连接，池里无空闲则阻塞等待
    }

    private void safeClose(ShardedJedis shardedJedis) { // safeClose（安全关闭）：归还连接到池，不是真断 TCP
        try {
            if (shardedJedis != null) {
                shardedJedis.close();                  // close() = 归还到连接池，类比图书馆还书
            }
        } catch (Exception e) {
            log.error("jedis close exception", e);     // 只记日志不抛异常——finally 里抛异常会压制原始异常
        }
    }

    // ==================== String 类型操作 ====================

    public void set(String cacheKey, String value) {   // set（设置）：对应 Redis 命令 SET key value
        if (value == null) {                           // null 值不写入 Redis
            return;
        }
        ShardedJedis shardedJedis = null;              // 先声明为 null，finally 里安全 close
        try {
            shardedJedis = instance();                 // 从连接池获取连接
            shardedJedis.set(cacheKey, value);         // 执行 SET 命令——写入缓存
        } catch (Exception e) {
            log.error("jedis.set exception, cacheKey:{},value:{}", cacheKey, value, e);
            throw e;                                   // 记日志后继续抛——不吞异常，让上层感知失败
        } finally {
            safeClose(shardedJedis);                   // 不管成功异常，一定归还连接
        }
    }

    public String get(String cacheKey) {               // get（获取）：对应 Redis 命令 GET key
        ShardedJedis shardedJedis = null;
        try {
            shardedJedis = instance();
            return shardedJedis.get(cacheKey);         // 执行 GET 命令——finally 在 return 之后依然执行
        } catch (Exception e) {
            log.error("jedis.get exception, cacheKey:{}", cacheKey, e);
            throw e;
        } finally {
            safeClose(shardedJedis);
        }
    }

    // ==================== Hash 类型操作 ====================

    public void hset(String cacheKey, String field, String value) { // hset（Hash Set）：对应 Redis 命令 HSET key field value
        ShardedJedis shardedJedis = null;
        try {
            shardedJedis = instance();
            shardedJedis.hset(cacheKey, field, value); // 执行 HSET——设 Hash 里一个 field 的值
        } catch (Exception e) {                        // Redis Hash = key 下存多组 field-value，类似 Map<String,String>
            log.error("jedis.hset exception, cacheKey:{},field:{},value:{}", cacheKey, field, value, e);
            throw e;
        } finally {
            safeClose(shardedJedis);
        }
    }

    /**
     * Hash 字段原子自增（hincrBy = Hash Increment By）
     *
     * <p>对应 Redis 命令：HINCRBY key field increment。<br>
     * <b>原子操作</b>（Atomic = 不可分割）：Redis 单线程执行，多客户端并发调无竞态条件。
     * MySQL 需 SELECT FOR UPDATE + UPDATE，Redis 一条命令搞定。<br>
     * sync 典型场景：抢票 hincrBy(key, field, -1) 扣票，回滚 hincrBy(key, field, 1) 加票。</p>
     */
    public void hincrBy(String cacheKey, String field, Long value) { // value 用 Long 不用 long——可为 null，更早暴露问题
        ShardedJedis shardedJedis = null;
        try {
            shardedJedis = instance();
            shardedJedis.hincrBy(cacheKey, field, value); // 原值 + value（value 正=加票，value 负=扣票），由调用方传进来
        } catch (Exception e) {
            log.error("jedis.hincrBy exception, cacheKey:{},field:{},value:{}", cacheKey, field, value, e);
            throw e;
        } finally {
            safeClose(shardedJedis);
        }
    }
}
