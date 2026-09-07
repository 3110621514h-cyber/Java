# mybatis-demo

MyBatis 入门示例项目（对应《第01章第1节 Mybatis的组件》教学案例）。

## 环境要求
- JDK 17+
- MySQL 8.0+
- Maven 3.x

## 使用步骤
1. 执行 `sql/mybatis_db.sql` 初始化数据库（自动创建 `mybatis_db` 库、`user` 表及 10 条测试数据）
2. 按需修改 `src/main/resources/db.properties` 中的数据库用户名/密码
3. 运行 `src/test/java/com/example/MybatisTest.java` 中的测试方法

## 项目结构
```
mybatis-demo/
├── pom.xml                       Maven 配置文件
├── sql/mybatis_db.sql            数据库初始化脚本
├── src/main/java/com/example/
│   ├── entity/User.java          用户实体类
│   └── mapper/UserMapper.java    用户 Mapper 接口
├── src/main/resources/
│   ├── db.properties             数据库配置文件
│   ├── mybatis-config.xml        MyBatis 全局配置文件
│   └── mapper/UserMapper.xml     用户 Mapper XML
└── src/test/java/com/example/
    └── MybatisTest.java          测试类
```
