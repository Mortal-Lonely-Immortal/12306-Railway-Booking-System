package com.next.rag;

import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.Driver;
import org.neo4j.driver.GraphDatabase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Neo4j 图数据库配置（GraphRAG 知识图谱的连接层）
 *
 * 干什么的？
 *   装配一个 Neo4j 的 Driver（驱动）Bean，供 GraphService 执行 Cypher 建图/查询。
 *
 * 为什么不用 Spring Data Neo4j，而用驱动直连？
 *   和 RagDataSourceConfig 里「RAG 用 JdbcTemplate 不用 MyBatis」一个道理：
 *   图谱操作就是发 Cypher 语句，不需要 repository 抽象；Spring Data Neo4j 在 Boot 2.7
 *   下要配 SDN 6.3，依赖重，还要求按它的注解风格写 repository。驱动直连几行搞定，零版本耦合。
 *   （这个项目和 Redis 用 JedisPool 直连、LangChain4j 手动 @Configuration 是同一个取舍。）
 *
 * 一个关键点：GraphDatabase.driver() 只创建驱动对象，并不真正建立连接——
 *   真正的连接在第一次执行查询时才发生。所以即使 Neo4j 容器没启动，
 *   应用照常能起来，只有调用 /rag/graph/* 接口时才会报连接错误。这叫「惰性连接」。
 */
@Configuration
public class Neo4jConfig {

    /** Bolt 协议连接串（Bolt = Neo4j 的二进制通信协议，类比 MySQL 的 3306 端口协议） */
    @Value("${neo4j.uri}")
    private String uri;

    /** 用户名（Neo4j 默认管理员账号固定叫 neo4j） */
    @Value("${neo4j.username}")
    private String username;

    /** 密码（容器首次启动时由 NEO4J_AUTH 环境变量设定） */
    @Value("${neo4j.password}")
    private String password;

    /**
     * 装配 Driver Bean。
     *
     * @Bean(destroyMethod = "close")：Spring 容器关闭时自动调 Driver.close()，
     *   释放底层连接池（Driver 内部自己维护一个连接池，类比 HikariCP 之于 JDBC）。
     */
    @Bean(destroyMethod = "close")
    public Driver neo4jDriver() {
        // AuthTokens.basic = 用户名密码认证（Basic Auth），另一种是 Kerberos/自定义 token
        return GraphDatabase.driver(uri, AuthTokens.basic(username, password));
    }
}
