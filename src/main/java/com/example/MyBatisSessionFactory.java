package com.example;

import java.io.IOException;
import java.io.InputStream;

import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;

/** 全局复用 MyBatis 会话工厂。 */
public final class MyBatisSessionFactory {
    private static final SqlSessionFactory FACTORY = buildFactory();

    private MyBatisSessionFactory() {
    }

    private static SqlSessionFactory buildFactory() {
        try (InputStream input = Resources.getResourceAsStream("mybatis-config.xml")) {
            return new SqlSessionFactoryBuilder().build(input);
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public static SqlSessionFactory get() {
        return FACTORY;
    }
}
