package com.example.mapper;

import com.example.entity.User;
import org.apache.ibatis.annotations.ResultMap;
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
    @ResultMap("com.example.mapper.UserMapper.userResultMap")
    List<User> findByUsernameLike(String username);
}
