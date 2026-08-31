package com.next.rag;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;

import javax.sql.DataSource;

/**
 * RAG 知识库数据源配置（PostgreSQL + pgvector）
 *
 * 为什么这里不用 MyBatis，而用 JdbcTemplate？
 *   RAG 的 SQL 很简单：插入一条 chunk、按向量相似度查 top-k，
 *   不需要复杂的 XML Mapper、没有多表 JOIN，用 JdbcTemplate 几行就够，
 *   还省去为它单独配 SqlSessionFactory 的样板代码。
 *
 * 和主库（MySQL）的关系：
 *   主库连 MySQL（用户/车次/订单/座位），这个类连的是另一个独立的数据库 PostgreSQL，
 *   Spring 里一个项目可以同时连多个不同种类的数据库，只要各自的数据源 Bean 命名不同即可。
 *   这里专门用 @Qualifier("ragJdbcTemplate") 区分，避免和主库的 JdbcTemplate 冲突。
 */
@Configuration                                  // 声明这是一个 Spring 配置类（会被 Spring 扫描并执行里面的 @Bean 方法）
public class RagDataSourceConfig {

    /**
     * 接收 application.properties 里 rag.datasource.* 开头的属性
     *
     * @ConfigurationProperties(prefix = "rag.datasource")
     *   会自动把配置文件里 rag.datasource.url / username / password / driver-class-name
     *   绑定到返回的 DataSourceProperties 对象的对应字段上。
     *
     * 为什么用 DataSourceProperties 而不是直接 new HikariDataSource() + @ConfigurationProperties？
     *   HikariDataSource 只有 setJdbcUrl()，没有 setUrl()；
     *   而配置文件里的键叫 url。直接绑会把 url 属性静默丢弃，导致连接串为空。
     *   DataSourceProperties 有 setUrl()，先接住 url，再转交给 HikariCP 的 jdbcUrl，这个坑项目里踩过。
     */
    @Bean(name = "ragDataSourceProperties")                                       // Bean 名字 ragDataSourceProperties
    @ConfigurationProperties(prefix = "rag.datasource")                          // 绑定 rag.datasource.* 前缀
    public DataSourceProperties ragDataSourceProperties() {
        return new DataSourceProperties();                                        // 返回一个空壳，由 Spring 负责往里填值
    }

    /**
     * 创建 PostgreSQL 的 HikariCP 连接池（rag 库）
     *
     * initializeDataSourceBuilder() 是 DataSourceProperties 提供的方法，
     * 它内部已经处理好 url → jdbcUrl 的映射，直接 .build() 出连接池即可。
     */
    @Bean(name = "ragDataSource")                                                  // Bean 名字 ragDataSource
    public DataSource ragDataSource(
            @Qualifier("ragDataSourceProperties") DataSourceProperties props) {   // 注入上面的属性 Bean
        return props.initializeDataSourceBuilder()                                 // 根据 url/用户名/密码/驱动构建连接池
                .type(HikariDataSource.class)                                      // 明确指定用 HikariCP（否则按 classpath 自动推断）
                .build();                                                          // 产出最终的连接池 DataSource
    }

    /**
     * 创建操作 rag 库的 JdbcTemplate
     *
     * JdbcTemplate 是 Spring 对 JDBC 的轻量封装：不用手写 Connection/PreparedStatement/ResultSet，
     * 一句 template.query(sql, mapper, args) 就能查数据。
     * 注入时用 @Qualifier("ragDataSource") 指定连的是 PostgreSQL，而不是主库 MySQL。
     */
    @Bean(name = "ragJdbcTemplate")                                                // Bean 名字 ragJdbcTemplate
    public JdbcTemplate ragJdbcTemplate(
            @Qualifier("ragDataSource") DataSource dataSource) {                  // 注入 PostgreSQL 数据源
        return new JdbcTemplate(dataSource);                                       // 包装成 JdbcTemplate 供 Service 使用
    }

    /**
     * PostgreSQL 专属事务管理器（rag 库）
     *
     * 为什么需要单独一个事务管理器？
     *   项目里主库 MySQL 已经有一个 @Primary 的事务管理器，@Transactional 不写名字时默认用它。
     *   而我们的摄入操作写的是 PostgreSQL，如果误用了 MySQL 的事务管理器，
     *   "存文档 + 存所有块"的原子性就失效了（事务管着 MySQL，实际操作却是 PostgreSQL，各提交各的）。
     *   所以这里单独建一个绑定 ragDataSource 的事务管理器，用 @Transactional 时显式指定它。
     */
    @Bean(name = "ragTransactionManager")                                          // Bean 名字 ragTransactionManager
    public DataSourceTransactionManager ragTransactionManager(
            @Qualifier("ragDataSource") DataSource dataSource) {                  // 注入 PostgreSQL 数据源
        return new DataSourceTransactionManager(dataSource);                       // 基于该数据源创建事务管理器
    }
}
