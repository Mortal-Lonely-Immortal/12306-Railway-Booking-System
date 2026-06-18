package com.next.db;


import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import io.shardingsphere.api.algorithm.masterslave.RoundRobinMasterSlaveLoadBalanceAlgorithm;
import io.shardingsphere.api.config.rule.MasterSlaveRuleConfiguration;
import io.shardingsphere.shardingjdbc.api.MasterSlaveDataSourceFactory;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;

import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.Map;
import java.util.Properties;



/**
 * 结构
 * @Configuration
@MapperScan(...)
public class BasicDataSourceConfig {

    // ① 定义数据源 Bean（主库 + 从库）
    masterDB() / slaveDB()

    // ② 主从读写分离
    masterSlaveDataSource()

    // ③ 事务管理器
    transactionManager()

    // ④ MyBatis SqlSessionFactory
    sqlSessionFactory() / sqlSessionTemplate()
}

 */

    @Configuration
@MapperScan(basePackages = "com.next.dao",sqlSessionTemplateRef = "sqlSessionTemplate")
/*
 @MapperScan(...) — 告诉 MyBatis 扫描哪个包下的 Mapper 接口
basePackages = "com.next.dao" — 扫描 dao 包下的所有 Mapper（SysUserMapper 那些
sqlSessionTemplateRef = "sqlSessionTemplate" — 这些 Mapper 用哪个数据库连接
*/
public class BasicDataSourceConfig { 

    /**
     * 主库 DataSourceProperties — 接收 spring.datasource-master.* 的属性绑定
     * Spring Boot 的 DataSourceProperties 能正确将 url 映射到 HikariCP 的 jdbcUrl
     */
    @Primary
    @Bean(name = "masterProperties")
    @ConfigurationProperties(prefix = "spring.datasource-master")
    public DataSourceProperties masterProperties() {
        return new DataSourceProperties();
    }

    @Bean(name = "slaveProperties")
    @ConfigurationProperties(prefix = "spring.datasource-slave")
    public DataSourceProperties slaveProperties() {
        return new DataSourceProperties();
    }

    @Primary
    @Bean(name = DataSources.MASTER_DB)
    public DataSource masterDB(@Qualifier("masterProperties") DataSourceProperties props) {
        // ★ 修复：Sharding-JDBC 3.1.0 在构造时立即调用 getConnection() 探测数据库类型，
        // 而 DataSourceBuilder.build() 返回的 HikariDataSource 可能还没有正确设置 jdbcUrl，
        // 导致 HikariConfig.validate() 抛出 "jdbcUrl is required with driverClassName"。
        // 改成显式 new HikariDataSource() 并在构造时传入 jdbcUrl，确保连接池初始化完成。
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(props.getUrl());
        ds.setUsername(props.getUsername());
        ds.setPassword(props.getPassword());
        ds.setDriverClassName(props.getDriverClassName());
        return ds;
    }

    @Bean(name = DataSources.SLAVE_DB)
    public DataSource slaveDB(@Qualifier("slaveProperties") DataSourceProperties props) {
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(props.getUrl());
        ds.setUsername(props.getUsername());
        ds.setPassword(props.getPassword());
        ds.setDriverClassName(props.getDriverClassName());
        return ds;
    }

    @Bean(name = "masterSlaveDataSource")
    public DataSource masterDataSource(
            @Qualifier(DataSources.MASTER_DB) DataSource masterDB,   // @Qualifier 按名称注入，取 masterDB 那个 Bean
            @Qualifier(DataSources.SLAVE_DB) DataSource slaveDB     // 同理注入从库 slaveDB
    ) throws SQLException {

        Map<String, DataSource> dataSourceMap = Maps.newHashMap();   // Guava 创建 Map，写 {主库→xxx, 从库→xxx}
        dataSourceMap.put(DataSources.MASTER_DB, masterDB);         // key="masterDB" → 主库数据源
        dataSourceMap.put(DataSources.SLAVE_DB, slaveDB);           // key="slaveDB"  → 从库数据源

        MasterSlaveRuleConfiguration masterSlaveRuleConfiguration =  // 定义主从读写分离规则
            new MasterSlaveRuleConfiguration(
                "ds_master_slave",                                   // 规则名称，任意命名
                DataSources.MASTER_DB,                               // 指定哪个是主库
                Lists.newArrayList(DataSources.SLAVE_DB),           // 从库列表（可以有多个从库）
                new RoundRobinMasterSlaveLoadBalanceAlgorithm()     // 轮询算法：读请求轮流分配到各从库
        );

        return MasterSlaveDataSourceFactory.createDataSource(       // 根据配置生成读写分离的数据源
            dataSourceMap,                                           // 所有数据源的映射表
            masterSlaveRuleConfiguration,                            // 主从规则
            Maps.newHashMap(),                                       // 额外配置（无）
            new Properties()                                         // 额外属性（无）
        );
    }

    /**
     * 主库事务管理器
     * @Primary  默认事务管理器，@Transactional 不指定时就用这个
     * 注入主库 DataSource，为它创建事务管理，控制 commit/rollback
     */
    @Primary
    @Bean
    public DataSourceTransactionManager transactionManager(
            @Qualifier(DataSources.MASTER_DB) DataSource masterDB   // 注入主库数据源
    ) {
        return new DataSourceTransactionManager(masterDB);         // 基于该数据源创建事务管理器
    }

    /**
     * 主库 MyBatis SqlSessionFactory
     *
     * SqlSessionFactoryBean 是"工厂"，不是最终产品：
     *   原材料（DataSource + Mapper XML 路径）
     *     → SqlSessionFactoryBean（工厂，负责解析 XML、配置 MyBatis、绑定数据源）
     *     → getObject() 生产出 SqlSessionFactory（最终注册到 Spring 容器的 Bean）
     *
     * 不能直接 new SqlSessionFactory，因为创建过程复杂，工厂类封装了这些步骤
     */
    @Primary
    @Bean
    public SqlSessionFactory sqlSessionFactory(
            @Qualifier(DataSources.MASTER_DB) DataSource masterDB   // 注入主库数据源
    ) throws Exception {
        SqlSessionFactoryBean factoryBean = new SqlSessionFactoryBean();  // ① 创建工厂
        factoryBean.setDataSource(masterDB);                               // ② 告诉工厂：用哪个数据源
        factoryBean.setMapperLocations(                                    // ③ 告诉工厂：XML 映射文件在哪
            new PathMatchingResourcePatternResolver().getResources("classpath:mappers/*.xml")
        );
        return factoryBean.getObject();                                    // ④ 工厂生产出 SqlSessionFactory
    }

    /**
     * 主库 MyBatis SqlSessionTemplate
     *
     * 是什么：MyBatis 的数据库会话入口，所有 Mapper 执行 SQL 时内部用的就是它。
     *        原生 SqlSession 不是线程安全的，每次请求要新建→用完关闭，很麻烦。
     *        SqlSessionTemplate 封装了这些，线程安全，只管调用就行。
     *
     * 为什么要手动创建：项目有多个数据库（主库、订单库、座位库），
     *        每个库需要自己的 SqlSessionTemplate，各自绑定不同数据源。
     *
     * @Primary  覆盖自动配置，把这个设为主库默认的 SqlSessionTemplate
     * @Bean("sqlSessionTemplate")  名称必须和类上 @MapperScan 的 sqlSessionTemplateRef 对应
     *         → dao 包下的 Mapper 通过这个名字的 Template 连接主库执行 SQL
     *
     * 调用链路（你感知不到，全在幕后运行）：
     *   你调用 mapper.selectByPrimaryKey(1)
     *     → Mapper 代理（MyBatis 自动生成的实现类）
     *       → SqlSessionTemplate（线程安全地打开/关闭会话）
     *         → SqlSessionFactory → DataSource → 执行 XML 里的 SQL
     *           → 返回结果给你
     */
    @Primary
    @Bean("sqlSessionTemplate")
    public SqlSessionTemplate sqlSessionTemplate(
            @Qualifier("sqlSessionFactory") SqlSessionFactory sqlSessionFactory  // 注入上面创建的 SqlSessionFactory
    ) {
        return new SqlSessionTemplate(sqlSessionFactory);  // 封装为线程安全的 SqlSessionTemplate
    }

}