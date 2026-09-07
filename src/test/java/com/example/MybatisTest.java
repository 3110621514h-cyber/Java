package com.example;

import com.example.entity.User;
import com.example.mapper.UserMapper;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.junit.Before;
import org.junit.Test;

import java.io.InputStream;
import java.util.Date;
import java.util.List;

/**
 * MyBatis 测试类
 * 覆盖：查询全部 / 按ID查询 / 新增 / 更新 / 删除 / 模糊查询
 */
public class MybatisTest {

    /**
     * mybatis中的核心类
     * SqlSessionFactory：数据库连接工厂（全局唯一）
     * SqlSession：数据库连接 session，类似 Connection 对象
     */
    private SqlSessionFactory sqlSessionFactory;

    /** 每个测试方法执行前构建 SqlSessionFactory（读取全局配置文件） */
    @Before
    public void init() throws Exception {
        InputStream is = Resources.getResourceAsStream("mybatis-config.xml");
        sqlSessionFactory = new SqlSessionFactoryBuilder().build(is);
    }

    @Test
    public void testFindAll() {
        System.out.println("========== 测试查询所有用户 ==========");
        SqlSession sqlSession = sqlSessionFactory.openSession();
        UserMapper userMapper = sqlSession.getMapper(UserMapper.class);
        List<User> users = userMapper.findAll();
        for (User user : users) {
            System.out.println(user);
        }
        sqlSession.close();
    }

    @Test
    public void testFindById() {
        System.out.println("========== 测试根据ID查询用户 ==========");
        SqlSession sqlSession = sqlSessionFactory.openSession();
        UserMapper userMapper = sqlSession.getMapper(UserMapper.class);
        // 动态取一个真实存在的 id（表中第一条），避免硬编码 id 在数据变动后失效
        Integer existId = userMapper.findAll().get(0).getId();
        User user = userMapper.findById(existId);
        System.out.println(user);
        sqlSession.close();
    }

    @Test
    public void testAddUser() {
        System.out.println("========== 测试添加用户 ==========");
        SqlSession sqlSession = sqlSessionFactory.openSession();
        UserMapper userMapper = sqlSession.getMapper(UserMapper.class);
        User user = new User();
        // 用户名加时间戳，保证每次运行都唯一，可重复执行不冲突（username 列有唯一约束）
        user.setUsername("测试用户" + System.currentTimeMillis());
        user.setPassword("123456");
        user.setEmail("test" + System.currentTimeMillis() + "@qq.com");
        user.setCreateTime(new Date());
        int rows = userMapper.addUser(user);
        System.out.println("影响行数：" + rows);
        System.out.println("自增主键：" + user.getId());
        sqlSession.commit();
        sqlSession.close();
    }

    @Test
    public void testUpdateUser() {
        System.out.println("========== 测试更新用户 ==========");
        SqlSession sqlSession = sqlSessionFactory.openSession();
        UserMapper userMapper = sqlSession.getMapper(UserMapper.class);
        // 动态取一个真实存在的 id，避免 id=1 被删除后 findById 返回 null 导致 NPE
        User user = userMapper.findById(userMapper.findAll().get(0).getId());
        user.setUsername("更新后的用户名");
        user.setEmail("update@qq.com");
        user.setUpdateTime(new Date());
        int rows = userMapper.updateUser(user);
        System.out.println("影响行数：" + rows);
        sqlSession.commit();
        sqlSession.close();
    }

    @Test
    public void testDeleteUser() {
        System.out.println("========== 测试删除用户 ==========");
        SqlSession sqlSession = sqlSessionFactory.openSession();
        UserMapper userMapper = sqlSession.getMapper(UserMapper.class);
        // 先插入一条临时数据拿到自增 id，再删除它：保证每次都能真实删除 1 行，且不动基础测试数据
        User tempUser = new User();
        tempUser.setUsername("待删除用户" + System.currentTimeMillis());
        tempUser.setPassword("123456");
        tempUser.setEmail("del" + System.currentTimeMillis() + "@qq.com");
        userMapper.addUser(tempUser);
        int rows = userMapper.deleteUser(tempUser.getId());
        System.out.println("影响行数：" + rows);
        sqlSession.commit();
        sqlSession.close();
    }

    @Test
    public void testFindByUsernameLike() {
        System.out.println("========== 测试根据用户名模糊查询 ==========");
        SqlSession sqlSession = sqlSessionFactory.openSession();
        UserMapper userMapper = sqlSession.getMapper(UserMapper.class);
        List<User> users = userMapper.findByUsernameLike("test");
        for (User user : users) {
            System.out.println(user);
        }
        sqlSession.close();
    }
}
