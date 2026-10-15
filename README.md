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

## 查询接口
完成 MySQL 配置并初始化 `mybatis_db` 后，在 IntelliJ IDEA 中打开 `src/main/java/com/example/Application.java`，运行 `main` 方法启动接口：

默认服务地址为 `http://localhost:8080/api/`。

- `GET http://localhost:8080/api/users`：查询全部用户
- `GET http://localhost:8080/api/users?username=test`：按用户名模糊查询
- `GET http://localhost:8080/api/hello-world`：检查接口服务状态

用户查询以 JSON 返回，不包含密码字段。

## 客户、供应商、商品查询
先执行 `sql/customer_supplier_product.sql` 创建表和测试数据，然后访问：

- `GET http://localhost:8080/api/product-trace?productId=2`：查看商品由谁提供、哪些客户购买、哪家供应商售后
- `GET http://localhost:8080/api/supplier-trace?supplierId=1`：查看供应商提供的商品、购买客户和售后供应商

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
