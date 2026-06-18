package com.next.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import javax.annotation.Resource;
import java.util.Map;

@Service
@Slf4j
public class TrainCacheService {

    @Resource(name = "jedisPool")
    private JedisPool jedisPool;

    private Jedis instance() {
        return jedisPool.getResource();
    }

    private void safeClose(Jedis jedis) {
        try {
            if (jedis != null) {
                jedis.close();
            }
        } catch (Exception e) {
            log.error("jedis close exception", e);
        }
    }

    public void set(String cacheKey, String value) {
        if (value == null) {
            return;
        }
        Jedis jedis = null;
        try {
            jedis = instance();
            jedis.set(cacheKey, value);
        } catch (Exception e) {
            log.error("jedis.set exception, cacheKey:{},value:{}", cacheKey, value, e);
            throw e;
        } finally {
            safeClose(jedis);
        }
    }

    public String get(String cacheKey) {
        Jedis jedis = null;
        try {
            log.debug("jedis.get start, cacheKey:{}", cacheKey);
            jedis = instance();
            log.debug("jedis.get got resource, cacheKey:{}", cacheKey);
            String result = jedis.get(cacheKey);
            log.debug("jedis.get done, cacheKey:{}, resultLen:{}", cacheKey, result != null ? result.length() : 0);
            return result;
        } catch (Exception e) {
            log.error("jedis.get exception, cacheKey:{}", cacheKey, e);
            throw e;
        } finally {
            safeClose(jedis);
        }
    }

    public String hget(String cacheKey, String field) {
        Jedis jedis = null;
        try {
            log.debug("jedis.hget start, key:{}, field:{}", cacheKey, field);
            jedis = instance();
            log.debug("jedis.hget got resource, key:{}", cacheKey);
            String result = jedis.hget(cacheKey, field);
            log.debug("jedis.hget done, key:{}, field:{}, result:{}", cacheKey, field, result);
            return result;
        } catch (Exception e) {
            log.error("jedis.hget exception, cacheKey:{},field:{}", cacheKey, field, e);
            throw e;
        } finally {
            safeClose(jedis);
        }
    }

    public Map<String, String> hgetAll(String cacheKey) {
        Jedis jedis = null;
        try {
            jedis = instance();
            return jedis.hgetAll(cacheKey);
        } catch (Exception e) {
            log.error("jedis.hgetAll exception, cacheKey:{}", cacheKey, e);
            throw e;
        } finally {
            safeClose(jedis);
        }
    }

    public void hset(String cacheKey, String field, String value) {
        Jedis jedis = null;
        try {
            jedis = instance();
            jedis.hset(cacheKey, field, value);
        } catch (Exception e) {
            log.error("jedis.hset exception, cacheKey:{},field:{},value:{}", cacheKey, field, value, e);
            throw e;
        } finally {
            safeClose(jedis);
        }
    }

    public void hincrBy(String cacheKey, String field, Long value) {
        Jedis jedis = null;
        try {
            jedis = instance();
            jedis.hincrBy(cacheKey, field, value);
        } catch (Exception e) {
            log.error("jedis.hincrBy exception, cacheKey:{},field:{},value:{}", cacheKey, field, value, e);
            throw e;
        } finally {
            safeClose(jedis);
        }
    }
}
