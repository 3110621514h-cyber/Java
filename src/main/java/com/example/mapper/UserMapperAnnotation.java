package com.example.mapper;

import com.example.entity.User;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * 用户 Mapper 接口（注解方式）
 *
 * 本节演示：
 * 1. 使用注解编写 SQL（无需 XML）
 * 2. 注解方式的日志记录
 * 3. 注解与 XML 方式的对比
 *
 * @version 1.0
 */
public interface UserMapperAnnotation {

    /**
     * 查询所有用户（注解方式）
     * 日志输出：SQL 语句会正常记录
     */
    @Select("SELECT * FROM user")
    List<User> findAll();

    /**
     * 根据ID查询用户（注解方式）
     * 日志输出：会显示参数值
     */
    @Select("SELECT * FROM user WHERE id = #{id}")
    User findById(Integer id);

    /**
     * 添加用户（注解方式）
     * 日志输出：会显示插入的参数
     */
    @Insert("INSERT INTO user(username, password, email) VALUES(#{username}, #{password}, #{email})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int addUser(User user);

    /**
     * 更新用户（注解方式）
     * 日志输出：会显示更新的参数
     */
    @Update("UPDATE user SET username = #{username}, password = #{password}, email = #{email} WHERE id = #{id}")
    int updateUser(User user);

    /**
     * 删除用户（注解方式）
     * 日志输出：会显示删除的参数
     */
    @Delete("DELETE FROM user WHERE id = #{id}")
    int deleteUser(Integer id);

    /**
     * 根据用户名模糊查询（注解方式）
     * 注意：${value} 是字符串拼接，有 SQL 注入风险
     * 日志输出：会显示完整的 SQL 语句
     */
    @Select("SELECT * FROM user WHERE username = '%${value}%'")
    List<User> findByUsernameLike(String username);

    /**
     * 注解方式 2: 在方法上定义【命名 ResultMap】，供 @ResultMap 重复引用
     * 适合多个方法共用同一套映射
     *
     * 等价 XML：
     * <resultMap id="annoUserMap" type="com.example.entity.User">
     *     <id property="id" column="id"/>
     *     <result property="createTime" column="created_at"/>
     *     ...
     * </resultMap>
     *
     * 注意：时间列按本项目建表脚本 sql/mybatis_db.sql 使用 created_at / updated_at，
     *       若照抄教程中的 create_time / update_time，这两列会映射为 null。
     */
    @Select("SELECT * FROM user WHERE id = #{id}")
    @Results(id = "annoUserMap", value = {
            @Result(property = "id",       column = "id",           id = true),
            @Result(property = "username", column = "username"),
            @Result(property = "password", column = "password"),
            @Result(property = "email",    column = "email"),
            @Result(property = "createTime", column = "created_at"),
            @Result(property = "updateTime", column = "updated_at")
    })
    User findByIdWithAnnoMap(Integer id);

    /**
     * 复用上面定义的命名 ResultMap（id = "annoUserMap"），无需重复编写 @Results
     * 等价 XML 中 select 标签的 resultMap="annoUserMap"
     */
    @Select("SELECT * FROM user")
    @ResultMap("annoUserMap")
    List<User> findAllWithAnnoMap();

    /**
     * 注解方式 1: 匿名 @Results，只给当前方法用（不命名，无法被其他方法引用）
     * 注意：时间列按本项目建表脚本使用 created_at / updated_at
     */
    @Select("SELECT * FROM user WHERE id = #{id}")
    @Results({
            @Result(property = "id",       column = "id",           id = true),
            @Result(property = "username", column = "username"),
            @Result(property = "password", column = "password"),
            @Result(property = "email",    column = "email"),
            @Result(property = "createTime", column = "created_at"),
            @Result(property = "updateTime", column = "updated_at")
    })
    User findByIdAnno(Integer id);

    /**
     * 注解方式 4: @ResultMap 引用【XML 中定义的 ResultMap】—— 跨接口引用必须写全限定名
     * 注解写 SQL，column→property 映射复用 XML 的 userResultMap
     * 全限定名 = XML namespace + "." + resultMap id
     * 前提：mybatis-config-annotation.xml 中已注册 mapper/UserMapper.xml
     */
    @Select("SELECT * FROM user WHERE username LIKE CONCAT('%', #{kw}, '%')")
    @ResultMap("com.example.mapper.UserMapper.userResultMap")
    List<User> findLikeByXmlMap(@Param("kw") String keyword);

    /**
     * 注解方式的动态 SQL：用 <script> 标签把 XML 动态标签包进 @Select 字符串
     * 与 XML 版 findUsersByCondition 功能完全一致（对比 UserMapperTest.testDynamicIfWhere）
     * 注意：Java 字符串里双引号要转义成 \"，所以 test 属性里用了单引号
     */
    @Select("<script>" +
            "SELECT * FROM user " +
            "<where>" +
            "  <if test='username != null and username != \"\"'>" +
            "    AND username LIKE CONCAT('%', #{username}, '%')" +
            "  </if>" +
            "  <if test='email != null and email != \"\"'>" +
            "    AND email = #{email}" +
            "  </if>" +
            "  <if test='id != null'>" +
            "    AND id = #{id}" +
            "  </if>" +
            "</where>" +
            "</script>")
    @ResultMap("com.example.mapper.UserMapper.userResultMap")
    List<User> findUsersAnnoDynamic(User user);
}
