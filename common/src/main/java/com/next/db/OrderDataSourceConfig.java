package com.next.db;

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



/**
 * 订单库数据源配置
 *
 * 和 BasicDataSourceConfig 对比：
 *   BasicDataSourceConfig 连主库（masterDB + slaveDB 读写分离），扫描 dao 包
 *   OrderDataSourceConfig  连独立订单库（无分库），扫描 orderDao 包
 *
 * @MapperScan basePackages            扫描 orderDao 包下的 Mapper（TrainOrderMapper、TrainOrderDetailMapper）
 *             sqlSessionTemplateRef   对应下面创建的 Bean 名 "orderSqlSessionTemplate"
 *                                    这些 Mapper 通过它连接订单库，而非主库
 */
@Configuration
@MapperScan(basePackages = "com.next.orderDao", sqlSessionTemplateRef = "orderSqlSessionTemplate")
public class OrderDataSourceConfig {

    @Bean(name = "orderProperties")
    @ConfigurationProperties(prefix = "spring.datasource-order")
    public DataSourceProperties orderProperties() {
        return new DataSourceProperties();
    }

    @Bean(name = DataSources.TRAIN_ORDER_DB)
    public DataSource orderDB(@Qualifier("orderProperties") DataSourceProperties props) {
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(props.getUrl());
        ds.setUsername(props.getUsername());
        ds.setPassword(props.getPassword());
        ds.setDriverClassName(props.getDriverClassName());
        return ds;
    }

    /**
     * 订单库事务管理器
     */
    @Bean(name = "orderTransactionManager")
    public DataSourceTransactionManager orderTransactionManager(
            @Qualifier(DataSources.TRAIN_ORDER_DB) DataSource orderDB) {
        return new DataSourceTransactionManager(orderDB);
    }

    /**
     * 订单库 MyBatis SqlSessionFactory
     */
    @Bean(name = "orderSqlSessionFactory")
    public SqlSessionFactory orderSqlSessionFactory(
            @Qualifier(DataSources.TRAIN_ORDER_DB) DataSource orderDB) throws Exception {
        SqlSessionFactoryBean factoryBean = new SqlSessionFactoryBean();
        factoryBean.setDataSource(orderDB);
        factoryBean.setMapperLocations(
            new PathMatchingResourcePatternResolver().getResources("classpath:orderMappers/*.xml")
        );
        return factoryBean.getObject();
    }

    /**
     * 订单库 MyBatis SqlSessionTemplate
     */
    @Bean("orderSqlSessionTemplate")
    public SqlSessionTemplate orderSqlSessionTemplate(
            @Qualifier("orderSqlSessionFactory") SqlSessionFactory orderSqlSessionFactory) {
        return new SqlSessionTemplate(orderSqlSessionFactory);
    }
}
