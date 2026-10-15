package com.example;

import com.example.entity.User;
import com.example.mapper.UserMapperAnnotation;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.junit.Before;
import org.junit.Test;

import java.io.InputStream;
import java.util.Date;
import java.util.List;

public class UserMapperAnnotationTest {

    private SqlSessionFactory sqlSessionFactory;

    @Before
    public void init() throws Exception {
        String resource = "mybatis-config-annotation.xml"; //读取annotation的配置文件路径
        InputStream is = Resources.getResourceAsStream(resource);
        sqlSessionFactory = new SqlSessionFactoryBuilder().build(is);
    }

    @Test
    public void testFindAll() {
        System.out.println("========== 测试注解方式查询所有用户 ==========");

        SqlSession sqlSession = sqlSessionFactory.openSession();
        //获取定义的UserMapperAnnotation接口的实现类
        UserMapperAnnotation userMapper = sqlSession.getMapper(UserMapperAnnotation.class);

        List<User> users = userMapper.findAll();
        for (User user : users) {
            System.out.println(user);
        }

        sqlSession.close();
    }

    @Test
    public void testFindById() {
        System.out.println("========== 测试注解方式根据ID查询 ==========");

        SqlSession sqlSession = sqlSessionFactory.openSession();
        UserMapperAnnotation userMapper = sqlSession.getMapper(UserMapperAnnotation.class);

        //动态取一个真实存在的id，避免依赖 id=1 是否还在库里
        List<User> users = userMapper.findAll();
        Integer id = users.isEmpty() ? 1 : users.get(0).getId();
        User user = userMapper.findById(id);
        System.out.println(user);

        sqlSession.close();
    }

    @Test
    public void testAddUser() {
        System.out.println("========== 测试注解方式添加用户 ==========");

        SqlSession sqlSession = sqlSessionFactory.openSession();
        UserMapperAnnotation userMapper = sqlSession.getMapper(UserMapperAnnotation.class);

        //使用时间戳生成唯一用户名/邮箱，任意次数重跑都不会触发唯一约束冲突
        long ts = System.currentTimeMillis();
        User user = new User();
        user.setUsername("Test_annotation_add" + ts);
        user.setPassword("123456");
        user.setEmail("anno" + ts + "@qq.com");
        user.setCreateTime(new Date());

        int rows = userMapper.addUser(user);
        System.out.println("影响行数：" + rows);
        System.out.println("自增主键：" + user.getId());

        sqlSession.commit();
        sqlSession.close();
    }

    @Test
    public void testUpdateUser() {
        System.out.println("========== 测试注解方式更新用户 ==========");

        SqlSession sqlSession = sqlSessionFactory.openSession();
        UserMapperAnnotation userMapper = sqlSession.getMapper(UserMapperAnnotation.class);

        //先插入一条自己的数据再更新，避免依赖 id=1 是否存在
        long ts = System.currentTimeMillis();
        User user = new User();
        user.setUsername("注解更新测试" + ts);
        user.setPassword("123456");
        user.setEmail("annoUpd" + ts + "@qq.com");
        userMapper.addUser(user);

        user.setUsername("Test_annotation_update" + ts);
        user.setPassword("123456");
        user.setEmail("annoUpdate" + ts + "@qq.com");
        user.setUpdateTime(new Date());

        int rows = userMapper.updateUser(user);
        System.out.println("影响行数：" + rows);

        sqlSession.commit();
        sqlSession.close();
    }

    @Test
    public void testDeleteUser() {
        System.out.println("========== 测试注解方式删除用户 ==========");

        SqlSession sqlSession = sqlSessionFactory.openSession();
        UserMapperAnnotation userMapper = sqlSession.getMapper(UserMapperAnnotation.class);

        //插入一条自己的数据再删除，不再动基础数据 id=1
        long ts = System.currentTimeMillis();
        User user = new User();
        user.setUsername("注解删除测试" + ts);
        user.setPassword("123456");
        user.setEmail("annoDel" + ts + "@qq.com");
        userMapper.addUser(user);

        int rows = userMapper.deleteUser(user.getId());
        System.out.println("影响行数：" + rows);

        sqlSession.commit();
        sqlSession.close();
    }

    //根据用户名模糊查询 #{} 和 ${} 的区别
    //#{value} 是参数绑定，不会被 SQL 注入  使用的是?占位符
    //${value} 是字符串拼接，有 SQL 注入风险  '%${value}%'
    // select * from user where uname='user' and password='123456' or 1=1
    @Test
    public void testFindByUsername() {
        System.out.println("========== 测试注解方式根据用户名模糊查询 ==========");

        SqlSession sqlSession = sqlSessionFactory.openSession();

        UserMapperAnnotation userMapper = sqlSession.getMapper(UserMapperAnnotation.class);

        List<User> users = userMapper.findByUsernameLike("z");
        for (User user : users) {
            System.out.println(user);
        }

        sqlSession.close();
    }

    @Test
    public void testFindByIdWithAnnoMap() {
        System.out.println("========== 测试注解方式命名ResultMap 根据ID查询 ==========");

        SqlSession sqlSession = sqlSessionFactory.openSession();
        UserMapperAnnotation userMapper = sqlSession.getMapper(UserMapperAnnotation.class);

        //注意：库里 id=1 可能被之前的删除测试删掉，这里用 id=2（如需 id=1，先执行 sql/fix_test_data.sql 恢复数据）
        User user = userMapper.findByIdWithAnnoMap(2);
        System.out.println(user);
        //验证时间列是否通过 @Results 正确映射
        System.out.println("createTime = " + user.getCreateTime() + ", updateTime = " + user.getUpdateTime());

        sqlSession.close();
    }

    @Test
    public void testFindAllWithAnnoMap() {
        System.out.println("========== 测试@ResultMap 复用命名ResultMap查询所有用户 ==========");

        SqlSession sqlSession = sqlSessionFactory.openSession();
        UserMapperAnnotation userMapper = sqlSession.getMapper(UserMapperAnnotation.class);

        List<User> users = userMapper.findAllWithAnnoMap();
        for (User user : users) {
            System.out.println(user);
        }

        sqlSession.close();
    }

    @Test
    public void testAnnoAnonymousResultMap() {
        System.out.println("========== ResultMap 注解方式 1: 匿名 @Results ==========");
        SqlSession sqlSession = sqlSessionFactory.openSession();
        UserMapperAnnotation mapper = sqlSession.getMapper(UserMapperAnnotation.class);

        //注意：用 id=2（基础数据稳定存在；id=1 可能被历史删除测试删掉）
        User user = mapper.findByIdAnno(2);
        System.out.println(user);
        System.out.println("createTime = " + user.getCreateTime() + ", updateTime = " + user.getUpdateTime());

        sqlSession.close();
    }

    @Test
    public void testAnnoRefXmlResultMap() {
        System.out.println("========== ResultMap 注解方式 4: @ResultMap 引用【XML 定义的 ResultMap】 ==========");
        System.out.println("         SQL 是注解写的，但 column→property 映射复用 XML 的 userResultMap");
        SqlSession sqlSession = sqlSessionFactory.openSession();
        UserMapperAnnotation mapper = sqlSession.getMapper(UserMapperAnnotation.class);

        List<User> users = mapper.findLikeByXmlMap("testuser");
        users.forEach(System.out::println);

        sqlSession.close();
    }

    @Test
    public void testAnnoDynamicScript() {
        System.out.println("========== 动态 SQL（注解方式）: <script> + <if> + <where> ==========");
        System.out.println("         对比 XML 版 testDynamicIfWhere，功能完全一致");
        SqlSession sqlSession = sqlSessionFactory.openSession();
        UserMapperAnnotation mapper = sqlSession.getMapper(UserMapperAnnotation.class);

        // 场景1: 只传 username
        User q1 = new User();
        q1.setUsername("testuser");
        System.out.println("--- 只按 username 查 ---");
        mapper.findUsersAnnoDynamic(q1).forEach(System.out::println);

        // 场景2: username + email
        User q2 = new User();
        q2.setUsername("testuser");
        q2.setEmail("testuser2@example.com");
        System.out.println("--- 按 username + email 查 ---");
        mapper.findUsersAnnoDynamic(q2).forEach(System.out::println);

        // 场景3: 什么都不传 → <where> 自动去掉 WHERE
        User q3 = new User();
        System.out.println("--- 无条件（<where> 自动处理空条件） ---");
        mapper.findUsersAnnoDynamic(q3).forEach(System.out::println);

        sqlSession.close();
    }

}
