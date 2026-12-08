package edu.lab.cms.config;

import com.alibaba.druid.pool.DruidDataSource;
import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.BlockAttackInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import javax.sql.DataSource;
import org.apache.ibatis.logging.slf4j.Slf4jImpl;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * 持久层与事务核心配置类（Spring 根容器）：
 * 装配 Druid 连接池、MyBatis-Plus 拦截器链（分页/乐观锁/防全表更新删除）与元对象自动填充处理器。
 */
@Configuration
@ComponentScan("edu.lab.cms.service")
@MapperScan("edu.lab.cms.mapper")
@EnableTransactionManagement
public class DataConfig {
    /** 创建并配置 Druid 数据库连接池，凭据由运行环境注入。 */
    @Bean(destroyMethod = "close")
    public DruidDataSource dataSource(Environment env) {
        DruidDataSource pool = new DruidDataSource();
        pool.setDriverClassName("com.mysql.cj.jdbc.Driver");
        pool.setUrl(env.getRequiredProperty("CMS_DB_URL"));
        pool.setUsername(env.getRequiredProperty("CMS_DB_USER"));
        pool.setPassword(env.getRequiredProperty("CMS_DB_PASSWORD"));
        pool.setMaxActive(20);
        pool.setMaxWait(6000);
        pool.setValidationQuery("SELECT 1");
        pool.setTestWhileIdle(true);
        return pool;
    }

    /** 装配 MyBatis-Plus SqlSessionFactory，统一开启驼峰映射、三大内部拦截器与时间自动填充。 */
    @Bean
    public MybatisSqlSessionFactoryBean sqlSessionFactory(DataSource dataSource) throws java.io.IOException {
        MybatisConfiguration settings = new MybatisConfiguration();
        settings.setMapUnderscoreToCamelCase(true);
        settings.setLogImpl(Slf4jImpl.class);

        // 注册 MyBatis-Plus 拦截器：分页限流(<=100)、乐观锁与防全表更新/删除保护
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        PaginationInnerInterceptor pagination = new PaginationInnerInterceptor(DbType.MYSQL);
        pagination.setMaxLimit(100L);
        interceptor.addInnerInterceptor(pagination);
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        interceptor.addInnerInterceptor(new BlockAttackInnerInterceptor());

        // 挂载自动填充处理器，新增/更新实体时自动维护 createdAt 与 updatedAt
        GlobalConfig globalConfig = new GlobalConfig();
        globalConfig.setMetaObjectHandler(new CmsMetaObjectHandler());

        MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setConfiguration(settings);
        factory.setGlobalConfig(globalConfig);
        factory.setPlugins(interceptor);
        factory.setMapperLocations(new PathMatchingResourcePatternResolver().getResources("classpath*:mapper/*.xml"));
        return factory;
    }

    /** 声明式事务管理器，支撑 @Transactional 原子提交与异常回滚。 */
    @Bean
    public DataSourceTransactionManager transactionManager(DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }
}

