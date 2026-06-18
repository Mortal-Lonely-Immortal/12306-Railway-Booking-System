package com.next.db;

import com.google.common.collect.Maps;
import io.shardingsphere.api.config.rule.ShardingRuleConfiguration;
import io.shardingsphere.api.config.rule.TableRuleConfiguration;
import io.shardingsphere.api.config.strategy.StandardShardingStrategyConfiguration;
import io.shardingsphere.shardingjdbc.api.ShardingDataSourceFactory;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;

import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 座位库数据源配置（分库分表）
 *
 * 和其他两个配置类的区别：
 *   BasicDataSourceConfig  单库 + 主从读写分离
 *   OrderDataSourceConfig   单库（订单库独立）
 *   SeatDataSourceConfig    分库分表（5 个库 × 10 张表 = 座位数据分散存储）
 *
 * sqlSessionTemplateRef = "trainSeatSqlSessionTemplate"
 *   告诉 seatDao 包下的 Mapper：连座位库时用名字叫 "trainSeatSqlSessionTemplate" 的 SqlSessionTemplate。
 *   这个 Template 在下面创建，绑定的是分库分表后的 ShardingDataSource，而非单一数据库。
 *   Mapper 无需感知底层是 5 个库、10 张表，Sharding-JDBC 自动路由。
 */
@Configuration              // 声明这是一个 Spring 配置类
@MapperScan(basePackages = "com.next.seatDao", sqlSessionTemplateRef = "trainSeatSqlSessionTemplate")  // 扫描 seatDao 包，绑定座位库的 SqlSessionTemplate
public class SeatDataSourceConfig {

    /**
     * 座位分库 DataSourceProperties — 接收各自前缀的属性绑定
     * 用 DataSourceProperties 而非 DataSourceBuilder.build() 直接暴露给 @ConfigurationProperties，
     * 因为 HikariDataSource 没有 setUrl()，只有 setJdbcUrl()，直接绑会静默丢弃 url 属性。
     */
    @Bean(name = "trainSeatDB1Properties")
    @ConfigurationProperties(prefix = "spring.datasource-train-seat-1")
    public DataSourceProperties trainSeatDB1Properties() {
        return new DataSourceProperties();
    }

    @Bean(name = "trainSeatDB2Properties")
    @ConfigurationProperties(prefix = "spring.datasource-train-seat-2")
    public DataSourceProperties trainSeatDB2Properties() {
        return new DataSourceProperties();
    }

    @Bean(name = "trainSeatDB3Properties")
    @ConfigurationProperties(prefix = "spring.datasource-train-seat-3")
    public DataSourceProperties trainSeatDB3Properties() {
        return new DataSourceProperties();
    }

    @Bean(name = "trainSeatDB4Properties")
    @ConfigurationProperties(prefix = "spring.datasource-train-seat-4")
    public DataSourceProperties trainSeatDB4Properties() {
        return new DataSourceProperties();
    }

    @Bean(name = "trainSeatDB5Properties")
    @ConfigurationProperties(prefix = "spring.datasource-train-seat-5")
    public DataSourceProperties trainSeatDB5Properties() {
        return new DataSourceProperties();
    }

    /**
     * 座位分库 1
     * initializeDataSourceBuilder() 内部将 DataSourceProperties 的 url 映射到 HikariCP 的 jdbcUrl
     */
    @Bean(name = DataSources.TRAIN_SEAT_DB_1)
    public DataSource trainSeatDB1(@Qualifier("trainSeatDB1Properties") DataSourceProperties props) {
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(props.getUrl());
        ds.setUsername(props.getUsername());
        ds.setPassword(props.getPassword());
        ds.setDriverClassName(props.getDriverClassName());
        return ds;
    }

    @Bean(name = DataSources.TRAIN_SEAT_DB_2)
    public DataSource trainSeatDB2(@Qualifier("trainSeatDB2Properties") DataSourceProperties props) {
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(props.getUrl());
        ds.setUsername(props.getUsername());
        ds.setPassword(props.getPassword());
        ds.setDriverClassName(props.getDriverClassName());
        return ds;
    }

    @Bean(name = DataSources.TRAIN_SEAT_DB_3)
    public DataSource trainSeatDB3(@Qualifier("trainSeatDB3Properties") DataSourceProperties props) {
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(props.getUrl());
        ds.setUsername(props.getUsername());
        ds.setPassword(props.getPassword());
        ds.setDriverClassName(props.getDriverClassName());
        return ds;
    }

    @Bean(name = DataSources.TRAIN_SEAT_DB_4)
    public DataSource trainSeatDB4(@Qualifier("trainSeatDB4Properties") DataSourceProperties props) {
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(props.getUrl());
        ds.setUsername(props.getUsername());
        ds.setPassword(props.getPassword());
        ds.setDriverClassName(props.getDriverClassName());
        return ds;
    }

    @Bean(name = DataSources.TRAIN_SEAT_DB_5)
    public DataSource trainSeatDB5(@Qualifier("trainSeatDB5Properties") DataSourceProperties props) {
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(props.getUrl());
        ds.setUsername(props.getUsername());
        ds.setPassword(props.getPassword());
        ds.setDriverClassName(props.getDriverClassName());
        return ds;
    }

    /**
     * 座位库分库分表数据源（核心方法）
     *
     * 把 5 个独立的 DataSource 组装成一个支持分库分表的 ShardingDataSource
     * 后续 seatDao 下的 Mapper 通过这个数据源操作座位，无需感知分片逻辑
     */
    @Bean(name = "trainSeatShardingDataSource")
    public DataSource trainSeatShardingDataSource(
            @Qualifier(DataSources.TRAIN_SEAT_DB_1) DataSource trainSeatDB1,  // 注入座位分库1
            @Qualifier(DataSources.TRAIN_SEAT_DB_2) DataSource trainSeatDB2,  // 注入座位分库2
            @Qualifier(DataSources.TRAIN_SEAT_DB_3) DataSource trainSeatDB3,  // 注入座位分库3
            @Qualifier(DataSources.TRAIN_SEAT_DB_4) DataSource trainSeatDB4,  // 注入座位分库4
            @Qualifier(DataSources.TRAIN_SEAT_DB_5) DataSource trainSeatDB5   // 注入座位分库5
    ) throws SQLException {

        // ① 创建分片总规则
        ShardingRuleConfiguration shardingRuleConfig = new ShardingRuleConfiguration();

        // ② 建数据源映射表：把 5 个库的名字和对应的 DataSource 关联起来
        Map<String, DataSource> dataSourceMap = Maps.newHashMap();
        dataSourceMap.put(DataSources.TRAIN_SEAT_DB_1, trainSeatDB1);  // key="trainSeatDB1" → 分库1
        dataSourceMap.put(DataSources.TRAIN_SEAT_DB_2, trainSeatDB2);  // key="trainSeatDB2" → 分库2
        dataSourceMap.put(DataSources.TRAIN_SEAT_DB_3, trainSeatDB3);  // key="trainSeatDB3" → 分库3
        dataSourceMap.put(DataSources.TRAIN_SEAT_DB_4, trainSeatDB4);  // key="trainSeatDB4" → 分库4
        dataSourceMap.put(DataSources.TRAIN_SEAT_DB_5, trainSeatDB5);  // key="trainSeatDB5" → 分库5

        // ③ 创建逻辑表规则：告诉 Sharding-JDBC train_seat 表实际存在哪些库的哪些表里
        TableRuleConfiguration tableRuleConfig = new TableRuleConfiguration();
        tableRuleConfig.setLogicTable("train_seat");                    // 逻辑表名（代码里只用这个名字）
        tableRuleConfig.setActualDataNodes(                              // 实际数据节点：10 个真实表
            DataSources.TRAIN_SEAT_DB_1 + ".train_seat_1," +           // 库1.表1
            DataSources.TRAIN_SEAT_DB_2 + ".train_seat_2," +           // 库2.表2
            DataSources.TRAIN_SEAT_DB_3 + ".train_seat_3," +           // 库3.表3
            DataSources.TRAIN_SEAT_DB_4 + ".train_seat_4," +           // 库4.表4
            DataSources.TRAIN_SEAT_DB_5 + ".train_seat_5," +           // 库5.表5
            DataSources.TRAIN_SEAT_DB_1 + ".train_seat_6," +           // 库1.表6
            DataSources.TRAIN_SEAT_DB_2 + ".train_seat_7," +           // 库2.表7
            DataSources.TRAIN_SEAT_DB_3 + ".train_seat_8," +           // 库3.表8
            DataSources.TRAIN_SEAT_DB_4 + ".train_seat_9," +           // 库4.表9
            DataSources.TRAIN_SEAT_DB_5 + ".train_seat_10"             // 库5.表10
        );

        // ④ 设置分库策略：按 train_number_id % 5 决定数据落到哪个库
        //
        // 为什么分片键选 train_number_id？
        //   业务上查座位总是按车次查（用户搜"北京→上海"→找到车次→查该车次座位）
        //   同一车次的座位落在同一个库同一张表，查一次就全出来，不用跨 50 张表扫
        //   例：train_number_id=1007 → 库2.表7 → 一条 SQL 搞定
        tableRuleConfig.setDatabaseShardingStrategyConfig(
            new StandardShardingStrategyConfiguration(
                "train_number_id",                                  // 分片键（用来路由的字段）
                new TrainSeatDatabaseShardingAlgorithm()));         // 分库算法：train_number_id % 5 → 1~5

        // ⑤ 设置分表策略：按 train_number_id % 10 决定数据落到哪张表
        tableRuleConfig.setTableShardingStrategyConfig(
            new StandardShardingStrategyConfiguration(
                "train_number_id",                                  // 和分库同一个字段
                new TrainSeatTableShardingAlgorithm()));            // 分表算法：train_number_id % 10 → 1~10

        // ⑥ 把表规则注册到分片规则中
        shardingRuleConfig.getTableRuleConfigs().add(tableRuleConfig);

        // ⑦ 根据数据源映射 + 分片规则，创建最终的分片数据源
        return ShardingDataSourceFactory.createDataSource(
            dataSourceMap,          // 所有数据源
            shardingRuleConfig,     // 分片规则
            new ConcurrentHashMap<>(),  // 其他配置（无）
            new Properties());          // 其他属性（无）
    }

    /**
     * 座位库事务管理器
     * 注入分片数据源，管理跨库事务
     */
    @Bean(name = "trainSeatTransactionManager")
    public DataSourceTransactionManager trainSeatTransactionManager(
            @Qualifier("trainSeatShardingDataSource") DataSource dataSource) {     // 注入分片数据源
        return new DataSourceTransactionManager(dataSource);                       // 创建事务管理器
    }

    /**
     * 座位库 MyBatis SqlSessionFactory
     * Mapper XML 从 seatMappers/ 加载（注意：不是 mappers/，避免和主库的 XML 冲突）
     */
    @Bean(name = "trainSeatSqlSessionFactory")
    public SqlSessionFactory trainSeatSqlSessionFactory(
            @Qualifier("trainSeatShardingDataSource") DataSource dataSource)       // 注入分片数据源
            throws Exception {
        SqlSessionFactoryBean factoryBean = new SqlSessionFactoryBean();           // 创建工厂
        factoryBean.setDataSource(dataSource);                                      // 绑定分片数据源
        factoryBean.setMapperLocations(                                             // 加载座位库专属的 Mapper XML
            new PathMatchingResourcePatternResolver().getResources(
                "classpath:seatMappers/*.xml"));
        return factoryBean.getObject();                                             // 产出 SqlSessionFactory
    }

    /**
     * 座位库 MyBatis SqlSessionTemplate
     * Bean 名 "trainSeatSqlSessionTemplate" 必须和类上 @MapperScan 的 sqlSessionTemplateRef 一致
     * → seatDao 包下的 Mapper 通过这个 Template 连接座位分片数据源
     */
    @Bean(name = "trainSeatSqlSessionTemplate")
    public SqlSessionTemplate trainSeatSqlSessionTemplate(
            @Qualifier("trainSeatSqlSessionFactory") SqlSessionFactory sqlSessionFactory) {  // 注入座位库专属 Factory
        return new SqlSessionTemplate(sqlSessionFactory);                                    // 封装为线程安全的 Template
    }
}
