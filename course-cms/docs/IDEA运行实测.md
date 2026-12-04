# IntelliJ IDEA 运行实测

2026 年 11 月 19 日使用 IntelliJ IDEA 2025.3.3 打开 CMS 工程，从运行工具栏选择「CMS Tomcat 9」并启动。IDEA 中的 Maven 完成 WAR 打包，随后运行配置启动本机 MySQL 和 Tomcat 9.0.123。

| 检查项 | 实测结果 |
| --- | --- |
| IDEA 控制台 | Tomcat 部署 course-cms.war，Spring DispatcherServlet 初始化完成，HTTP 连接器在 127.0.0.1:18093 启动 |
| 进程归属 | 18093 的监听进程属于 IDEA 的 Maven 运行进程树 |
| 首页 | HTTP 200，返回内容工作台页面 |
| 健康检查 | HTTP 200，业务码 0，复测前数据库中有 3 条启用根分类 |
| 公开文章接口 | 业务码 0，回归前读取到 1 条已发布样例 |
| HTTP 业务回归 | 64 项全部通过，覆盖角色、分类、审核发布、事务回滚、日志及测试收尾 |

运行配置在 `.run/CMS Tomcat 9.run.xml` 中。复测详情见同目录的 `IDEA接口复测.json`。本机管理员密码从独立运行目录读取。

## 运行窗口截图

2026 年 11 月 25 日重新从 IDEA 运行「CMS Tomcat 9」。确认 18093 端口的进程归属 IDEA 运行进程树，首页、健康检查和分类分页接口均返回 HTTP 200。截图保留了 Tomcat 启动、健康检查查询和分页 SQL 日志，见 `运行截图/IDEA运行窗口.jpg`。
