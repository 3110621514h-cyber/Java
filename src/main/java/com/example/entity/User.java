package com.example.entity;

import java.util.Date;

/**
 * 用户实体类
 * 对应数据库表：user
 * 开启 mapUnderscoreToCamelCase=true 后自动映射：
 *   id          -> id
 *   username    -> username
 *   password    -> password
 *   email       -> email
 *   created_at  -> createTime
 *   updated_at  -> updateTime
 */
public class User {
    private Integer id;        // 用户ID（主键，自增）
    private String username;   // 用户名
    private String password;   // 密码
    private String email;      // 邮箱
    private Date createTime;   // 创建时间（对应 created_at）
    private Date updateTime;   // 更新时间（对应 updated_at）

    public User() {
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }

    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", username='" + username + '\'' +
                ", password='" + password + '\'' +
                ", email='" + email + '\'' +
                '}';
    }
}
