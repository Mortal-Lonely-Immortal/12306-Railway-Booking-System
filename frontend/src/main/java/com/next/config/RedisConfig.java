package com.next.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import java.time.Duration;

import redis.clients.jedis.JedisPoolConfig;

@Configuration
@Slf4j
public class RedisConfig {

    @Value("${redis.host:localhost}")
    private String host;

    @Value("${redis.port:6379}")
    private int port;

    @Bean(name = "jedisPool")
    public JedisPool jedisPool() {
        JedisPoolConfig poolConfig = new JedisPoolConfig();
        poolConfig.setMaxTotal(50);
        poolConfig.setMaxIdle(20);
        poolConfig.setMinIdle(5);
        poolConfig.setMaxWait(Duration.ofMillis(3000));
        log.info("JedisPool creating: host={}, port={}", host, port);
        JedisPool pool = new JedisPool(poolConfig, host, port, 3000);
        // Verify connection works
        try (Jedis jedis = pool.getResource()) {
            log.info("JedisPool test PING: {}", jedis.ping());
        } catch (Exception e) {
            log.error("JedisPool init test failed", e);
        }
        return pool;
    }
}
