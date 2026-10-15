package com.example;

import com.example.entity.User;
import com.example.mapper.UserMapper;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.InputStream;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UserMapperTest {

    private SqlSessionFactory sqlSessionFactory;
    private SqlSession sqlSession;

    @Before
    public void init() throws Exception {
        InputStream is = Resources.getResourceAsStream("mybatis-config.xml");
        sqlSessionFactory = new SqlSessionFactoryBuilder().build(is);
    }

    @After
    public void destroy() {
        if (sqlSession != null) {
            sqlSession.close();
        }
    }

    // ==================== XML方式的SQL查询 ====================

    @Test
    public void testFindAllByXml() {
        System.out.println("========== 测试查询所有用户 (XML方式) ==========");
        sqlSession = sqlSessionFactory.openSession();
        List<User> users = sqlSession.selectList("com.example.mapper.UserMapper.findAllByxml");
        for (User user : users) {
            System.out.println(user);
        }
    }

    @Test
    public void testFindByIdByXml() {
        System.out.println("========== 测试根据ID查询用户 (XML方式) ==========");
        sqlSession = sqlSessionFactory.openSession();
        User user = sqlSession.selectOne("com.example.mapper.UserMapper.findByIdXML", 7);
        System.out.println(user);
    }

    /**
     * 测试查询聚合函数
     */
    @Test
    public void testFindCountByXml() {
        System.out.println("========== 测试查询聚合函数 (XML方式) ==========");
        sqlSession = sqlSessionFactory.openSession();
        int count = sqlSession.selectOne("com.example.mapper.UserMapper.findCount");
        System.out.println(count);
    }

    @Test
    public void testFindByUsernameByXml() {
        System.out.println("========== 测试根据姓名查询用户 (XML方式) ==========");
        sqlSession = sqlSessionFactory.openSession();
        List<User> users = sqlSession.selectList("com.example.mapper.UserMapper.findByUsernameXML", "123456");
        System.out.println(users);
    }

    @Test
    public void testInsertByXml() {
        System.out.println("========== 测试添加用户 (XML方式) ==========");
        sqlSession = sqlSessionFactory.openSession();
        //使用时间戳生成唯一用户名/邮箱，任意次数重跑都不会触发唯一约束冲突
        long ts = System.currentTimeMillis();
        User user = new User();
        user.setUsername("TomCat" + ts);
        user.setPassword("123456");
        user.setEmail("test1234" + ts + "@qq.com");
        int rows = sqlSession.insert("com.example.mapper.UserMapper.addUserxml", user);
        System.out.println("影响行数：" + rows);
        sqlSession.commit();
    }

    @Test
    public void testFindByNameAndPass() {
        System.out.println("========== 测试多条件查询 (XML方式) ==========");
        sqlSession = sqlSessionFactory.openSession();

        User user = new User();
        user.setUsername("zhangsan");
        user.setPassword("pass111");

        List<User> users = sqlSession.selectList("com.example.mapper.UserMapper.findByNameAndPass", user);
        System.out.println(users);
    }

    @Test
    public void testFindByMap() {
        System.out.println("========== 测试Map多条件查询 ==========");
        sqlSession = sqlSessionFactory.openSession();
        Map<String, Object> map = new HashMap<>();
        map.put("abc", "123456");
        map.put("username", "lisi");
        List<User> users = sqlSession.selectList("com.example.mapper.UserMapper.findByMap", map);
        System.out.println(users);
    }

    // ==================== 接口方式的测试方法 ====================

    @Test
    public void testFindAll() {
        System.out.println("========== 测试查询所有用户 ==========");
        sqlSession = sqlSessionFactory.openSession();
        UserMapper userMapper = sqlSession.getMapper(UserMapper.class);
        List<User> users = userMapper.findAll();
        for (User user : users) {
            System.out.println(user);
        }
    }

    @Test
    public void testFindById() {
        System.out.println("========== 测试根据ID查询用户 ==========");
        sqlSession = sqlSessionFactory.openSession();
        UserMapper userMapper = sqlSession.getMapper(UserMapper.class);
        //动态取一个真实存在的id，避免依赖 id=1 是否还在库里
        List<User> users = userMapper.findAll();
        Integer id = users.isEmpty() ? 1 : users.get(0).getId();
        User user = userMapper.findById(id);
        System.out.println(user);
    }

    @Test
    public void testAddUser() {
        System.out.println("========== 测试添加用户 ==========");
        sqlSession = sqlSessionFactory.openSession();
        UserMapper userMapper = sqlSession.getMapper(UserMapper.class);
        //使用时间戳生成唯一用户名/邮箱，任意次数重跑都不会触发唯一约束冲突
        long ts = System.currentTimeMillis();
        User user = new User();
        user.setUsername("测试用户" + ts);
        user.setPassword("123456");
        user.setEmail("test" + ts + "@qq.com");
        user.setCreateTime(new Date());
        int rows = userMapper.addUser(user);
        System.out.println("影响行数：" + rows);
        System.out.println("自增主键：" + user.getId());
        sqlSession.commit();
    }

    @Test
    public void testUpdateUser() {
        System.out.println("========== 测试更新用户 ==========");
        sqlSession = sqlSessionFactory.openSession();
        UserMapper userMapper = sqlSession.getMapper(UserMapper.class);

        //先插入一条自己的数据再更新，避免依赖 id=1 是否存在
        long ts = System.currentTimeMillis();
        User user = new User();
        user.setUsername("更新测试" + ts);
        user.setPassword("123456");
        user.setEmail("update" + ts + "@qq.com");
        userMapper.addUser(user);

        user.setUsername("更新后的用户名" + ts);
        user.setEmail("update2" + ts + "@qq.com");
        user.setUpdateTime(new Date());
        int rows = userMapper.updateUser(user);
        System.out.println("影响行数：" + rows);
        sqlSession.commit();
    }

    @Test
    public void testDeleteUser() {
        System.out.println("========== 测试删除用户 ==========");
        sqlSession = sqlSessionFactory.openSession();
        UserMapper userMapper = sqlSession.getMapper(UserMapper.class);

        //插入一条自己的数据再删除，不再动基础数据 id=1
        long ts = System.currentTimeMillis();
        User user = new User();
        user.setUsername("删除测试" + ts);
        user.setPassword("123456");
        user.setEmail("delete" + ts + "@qq.com");
        userMapper.addUser(user);

        int rows = userMapper.deleteUser(user.getId());
        System.out.println("影响行数：" + rows);
        sqlSession.commit();
    }

    @Test
    public void testFindByUsernameLike() {
        System.out.println("========== 测试根据用户名模糊查询 ==========");
        sqlSession = sqlSessionFactory.openSession();
        UserMapper userMapper = sqlSession.getMapper(UserMapper.class);
        List<User> users = userMapper.findByUsernameLike("z");
        for (User user : users) {
            System.out.println(user);
        }
    }

    // ==================== 动态 SQL（XML 方式）====================

    @Test
    public void testDynamicIfWhere() {
        System.out.println("========== 动态 SQL 1: <if> + <where> 条件组合查询 ==========");
        sqlSession = sqlSessionFactory.openSession();
        UserMapper mapper = sqlSession.getMapper(UserMapper.class);

        // 场景1: 只传 username
        User q1 = new User();
        q1.setUsername("testuser");
        System.out.println("--- 只按 username 查 ---");
        mapper.findUsersByCondition(q1).forEach(System.out::println);

        // 场景2: username + email
        User q2 = new User();
        q2.setUsername("testuser");
        q2.setEmail("testuser2@example.com");
        System.out.println("--- 按 username + email 查 ---");
        mapper.findUsersByCondition(q2).forEach(System.out::println);

        // 场景3: 什么都不传 → <where> 自动去掉 WHERE
        User q3 = new User();
        System.out.println("--- 无条件（<where> 自动处理空条件） ---");
        mapper.findUsersByCondition(q3).forEach(System.out::println);
    }

    @Test
    public void testDynamicSet() {
        System.out.println("========== 动态 SQL 2: <set> 选择性更新 ==========");
        sqlSession = sqlSessionFactory.openSession();
        UserMapper mapper = sqlSession.getMapper(UserMapper.class);

        // 只更新 password，其余字段不动（id=7 为基础数据，重复执行是幂等的）
        User user = new User();
        user.setId(7);
        user.setPassword("newpass_456");
        user.setUpdateTime(new Date());

        int rows = mapper.updateUserSelective(user);
        System.out.println("更新影响行数：" + rows);

        sqlSession.commit();
    }

    @Test
    public void testDynamicChoose() {
        System.out.println("========== 动态 SQL 3: <choose>/<when>/<otherwise> 互斥分支 ==========");
        sqlSession = sqlSessionFactory.openSession();
        UserMapper mapper = sqlSession.getMapper(UserMapper.class);

        // 同时传 id 和 username → id 优先，username 被忽略
        User q1 = new User();
        q1.setId(1);
        q1.setUsername("testuser");
        System.out.println("--- id 优先（同时传 id 和 username，只按 id 查） ---");
        mapper.findUserPriority(q1).forEach(System.out::println);

        // 不传 id → 按 username
        User q2 = new User();
        q2.setUsername("testuser");
        System.out.println("--- 只传 username ---");
        mapper.findUserPriority(q2).forEach(System.out::println);

        // 什么都不传 → <otherwise> 兜底
        User q3 = new User();
        System.out.println("--- 什么都不传 → <otherwise> 兜底 ---");
        System.out.println("命中数量：" + mapper.findUserPriority(q3).size());

        sqlSession.close();
    }

    @Test
    public void testDynamicForeachIn() {
        System.out.println("========== 动态 SQL 4: <foreach> 批量查询（IN 条件） ==========");
        sqlSession = sqlSessionFactory.openSession();
        UserMapper mapper = sqlSession.getMapper(UserMapper.class);

        List<User> users = mapper.findByIds(Arrays.asList(1, 2, 3));
        users.forEach(System.out::println);

        sqlSession.close();
    }

    @Test
    public void testDynamicForeachBatchInsert() {
        System.out.println("========== 动态 SQL 5: <foreach> 批量插入 ==========");
        sqlSession = sqlSessionFactory.openSession();
        UserMapper mapper = sqlSession.getMapper(UserMapper.class);

        //时间戳保证 username/email 唯一，任意次数重跑不冲突
        long ts = System.currentTimeMillis();
        User u1 = new User();
        u1.setUsername("batch_p_" + ts);
        u1.setPassword("111111");
        u1.setEmail("p" + ts + "@test.com");
        u1.setCreateTime(new Date());
        u1.setUpdateTime(new Date());

        User u2 = new User();
        u2.setUsername("batch_q_" + ts);
        u2.setPassword("222222");
        u2.setEmail("q" + ts + "@test.com");
        u2.setCreateTime(new Date());
        u2.setUpdateTime(new Date());

        int rows = mapper.batchInsert(Arrays.asList(u1, u2));
        System.out.println("批量插入影响行数：" + rows);

        sqlSession.commit();
        sqlSession.close();
    }

    @Test
    public void testDynamicTrim() {
        System.out.println("========== 动态 SQL 6: <trim> 自定义裁剪 ==========");
        sqlSession = sqlSessionFactory.openSession();
        UserMapper mapper = sqlSession.getMapper(UserMapper.class);

        User q = new User();
        q.setUsername("testuser");

        mapper.findUsersByTrim(q).forEach(System.out::println);

        sqlSession.close();
    }

    @Test
    public void testDynamicInclude() {
        System.out.println("========== 动态 SQL 7: <sql> + <include> 复用片段 ==========");
        sqlSession = sqlSessionFactory.openSession();
        UserMapper mapper = sqlSession.getMapper(UserMapper.class);

        User q = new User();
        q.setUsername("testuser");

        mapper.findUsersWithInclude(q).forEach(System.out::println);

        sqlSession.close();
    }
}
