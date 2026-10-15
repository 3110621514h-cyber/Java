package com.example.mapper;

import com.example.entity.User;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 用户 Mapper 接口
 * 对应 Mapper XML：resources/mapper/UserMapper.xml（namespace=com.example.mapper.UserMapper）
 */
public interface UserMapper {

    /** 查询所有用户 */
    List<User> findAll();

    /** 根据 ID 查询用户 */
    User findById(Integer id);

    /** 新增用户（useGeneratedKeys 回填主键） */
    int addUser(User user);

    /** 更新用户 */
    int updateUser(User user);

    /** 删除用户 */
    int deleteUser(Integer id);

    /** 根据用户名模糊查询（@Select 注解方式，无需 XML） */
    @Select("SELECT * FROM user WHERE username LIKE CONCAT('%', #{username}, '%')")
    List<User> findByUsernameLike(String username);

    // ==================== 动态 SQL（XML 方式，语句在 resources/mapper/UserMapper.xml）====================

    /** 1. <if> + <where> 多条件任意组合查询 */
    List<User> findUsersByCondition(User user);

    /** 2. <set> 选择性更新（只更新非空字段，自动去末尾逗号） */
    int updateUserSelective(User user);

    /** 3. <choose>/<when>/<otherwise> 互斥分支（id 优先 → username → email → 兜底 1=1） */
    List<User> findUserPriority(User user);

    /** 4. <foreach> 批量查询：WHERE id IN (...) */
    List<User> findByIds(@Param("ids") List<Integer> ids);

    /** 5. <foreach> 批量插入 */
    int batchInsert(List<User> users);

    /** 6. <trim> 自定义裁剪（<where>/<set> 的底层实现） */
    List<User> findUsersByTrim(User user);

    /** 7. <sql> + <include> 复用 SQL 片段 */
    List<User> findUsersWithInclude(User user);
}
