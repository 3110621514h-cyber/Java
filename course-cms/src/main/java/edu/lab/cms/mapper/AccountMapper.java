package edu.lab.cms.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.*;

public interface AccountMapper {
    @Select("SELECT id, username, password_hash AS passwordHash, enabled FROM cms_user WHERE username = #{username}")
    Map<String, Object> byName(String username);

    @Select("SELECT id, username, enabled FROM cms_user WHERE id = #{id}")
    Map<String, Object> byId(long id);

    @Insert("INSERT INTO cms_user(username,password_hash) VALUES(#{name},#{hash})")
    int create(@Param("name") String name, @Param("hash") String hash);

    @Select("SELECT r.code FROM cms_role r JOIN cms_user_role ur ON ur.role_id=r.id WHERE ur.user_id=#{id} ORDER BY r.code")
    List<String> roles(long id);

    @Select("SELECT DISTINCT p.code FROM cms_user_role ur JOIN cms_role_permission rp ON rp.role_id=ur.role_id " +
            "JOIN cms_permission p ON p.id=rp.permission_id JOIN cms_user u ON u.id=ur.user_id AND u.enabled=1 WHERE ur.user_id=#{id}")
    List<String> permissions(long id);

    @Select("SELECT code, name FROM cms_role ORDER BY id")
    List<Map<String, Object>> availableRoles();

    @Insert("INSERT INTO cms_user_role(user_id,role_id) SELECT #{id},id FROM cms_role WHERE code=#{role}")
    int assign(@Param("id") long id, @Param("role") String role);

    @Delete("DELETE FROM cms_user_role WHERE user_id=#{id}")
    void clearRoles(long id);

    @Select("SELECT id FROM cms_user WHERE id=#{id} FOR UPDATE")
    Long lockUser(long id);

    @Select("SELECT u.id,u.username,u.enabled,GROUP_CONCAT(r.code ORDER BY r.code) AS roleCodes " +
            "FROM cms_user u LEFT JOIN cms_user_role ur ON ur.user_id=u.id LEFT JOIN cms_role r ON r.id=ur.role_id " +
            "GROUP BY u.id ORDER BY u.id DESC LIMIT #{size} OFFSET #{offset}")
    List<Map<String, Object>> all(@Param("size") int size, @Param("offset") long offset);

    @Select("SELECT COUNT(*) FROM cms_user")
    long count();
}
