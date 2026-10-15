MyBatis 基础实验项目
本项目为MyBatis课程实验，包含**XML映射方式、注解方式、多表关联查询拓展**，使用Maven构建，JUnit完成单元测试。

## 📖 实验简介
项目演示MyBatis核心使用流程：数据库映射、基础CRUD、动态SQL、Mapper注解开发；拓展实现多表连接查询，对比XML编写SQL与注解SQL两种开发模式。
使用MySQL作为数据库，Log4j输出SQL执行日志，Git进行版本管理。

## 📁 项目目录结构
```

mybatis-lab
├── pom.xml                                  # Maven依赖管理
├── README.md                                # 项目说明文档
├── sql
│   └── customer_supplier_product.sql        # 数据库建表与测试数据脚本
├── src
│   ├── main
│   │   ├── java/com/example
│   │   │   ├── Application.java             # SpringBoot启动类（拓展）
│   │   │   ├── HelloResource.java           # 简单Web接口（拓展）
│   │   │   ├── MyBatisSessionFactory.java   # MyBatis工具类，封装SqlSessionFactory
│   │   │   ├── entity
│   │   │   │   └── ProductTrace.java        # 实体类，映射数据库表
│   │   │   └── mapper
│   │   │       ├── UserMapper.java          # XML方式Mapper接口
│   │   │       ├── UserMapperAnnotation.java # 注解方式Mapper接口
│   │   │       └── BusinessMapper.java      # 业务Mapper，用于多表连接查询拓展
│   │   └── resources
│   │       ├── shturl.cc/xvgNn2              # Log4j日志配置，打印SQL
│   │       ├── log4j-shturl.cc/xvgNn2
│   │       ├── mybatis-config.xml           # MyBatis全局配置（XML版Mapper）
│   │       ├── mybatis-config-annotation.xml# MyBatis全局配置（注解版Mapper）
│   │       └── mapper
│   │           ├── UserMapper.xml           # User XML映射文件
│   │           └── BusinessMapper.xml       # 业务多表查询XML映射
│   └── test/java/com/example
│       ├── MybatisTest.java
│       ├── UserMapperTest.java              # XML版Mapper单元测试
│       └── UserMapperAnnotationTest.java    # 注解版Mapper单元测试

```

## 🛠️ 开发环境
- JDK 8+
- Maven 3.6+
- MySQL 8.0
- IDEA
- MyBatis 3
- JUnit 4
- Log4j

## 🚀 运行步骤
1. 克隆项目
```bash
git clone [https://github.com/](https://github.com/)你的用户名/mybatis-lab.git
cd mybatis-lab
```

2. 执行 `sql/customer_supplier_product.sql`，在MySQL中创建数据表，导入测试数据
3. 修改`mybatis-config.xml`数据库连接账号、密码
4. Maven加载依赖

```
mvn clean install
```

5. 运行JUnit测试类，验证CRUD、动态SQL、多表查询功能

## ✨ 实验内容

1. **Maven项目初始化**：配置pom依赖、阿里云镜像，Git版本管理
2. **MyBatis XML模式开发**
   - 实体类、Mapper接口、XML映射文件编写
   - 基础CRUD，主键回填
   - 动态SQL：`<where>` `<if>` `<trim>` `<set>` `<foreach>` `<choose>`
3. **MyBatis注解模式开发**：使用`@Select @Insert @Update @Delete`注解，不依赖XML文件
4. **日志调试**：Log4j输出完整执行SQL，方便排错
5. **拓展：多表连接查询**：BusinessMapper实现多表JOIN关联查询

## 📌 开发编写顺序

1. pom.xml 配置Maven依赖
2. 执行sql脚本，创建数据库与测试数据
3. 编写实体类 ProductTrace.java
4. 编写XML版 Mapper接口 UserMapper.java
5. 编写 UserMapper.xml SQL映射文件
6. 编写 mybatis-config.xml 全局配置
7. MyBatisSessionFactory 工具类封装SqlSessionFactory
8. log4j日志配置
9. 编写UserMapperTest单元测试，验证XML方式CRUD
10. 注解版Mapper UserMapperAnnotation.java + mybatis-config-annotation.xml
11. 注解单元测试 UserMapperAnnotationTest.java
12. 拓展：BusinessMapper，实现多表连接查询
13. SpringBoot拓展代码（Application、HelloResource）

## 📝 实验要点与踩坑记录

1. MyBatis配置文件标签顺序固定，顺序错误会直接报错
2. XML映射文件`namespace`必须与Mapper接口全类名一致，id和接口方法名匹配
3. 多参数传递需要`@Param`注解
4. 开启驼峰命名，实现数据库下划线字段自动映射实体驼峰属性
5. 注解开发与XML开发两种方式不要混用在同一个Mapper
6. 多表关联查询使用`resultMap`和`<association>`实现嵌套实体映射

## 📄 License

本项目仅用于课程实验学习。
