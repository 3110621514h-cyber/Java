# 企业级 CMS 内容管理系统课程设计

本工程用于《JAVA框架技术（一）》企业级 CMS 课程设计。代码以 `实验2_EMP员工管理_20261112/emp-mis` 的 `5ed374f` 提交为框架基线，使用独立的 `course_cms` 数据库。网页支持公开浏览、稿件工作流、分类维护、角色分配和日志查询。

## 本机运行

在 IntelliJ IDEA 打开项目目录并导入 pom.xml。选择右上角的「CMS Tomcat 9」并点击运行。配置先执行 Maven package，然后启动或复用本机 MySQL，并把 Tomcat 启动日志显示在 IDEA 的「运行」窗口。健康检查通过后，系统默认浏览器会自动打开 CMS 首页。项目编译目标为 Java 8，本机 Tomcat 使用 JDK 17。

在另一台 Windows 电脑上，先在「编辑配置」中调整 Tomcat、MySQL、运行目录、JDK 和 PowerShell 7 的路径。只需要构建 WAR 时，选择「CMS Maven 构建」。

在 PowerShell 7 中进入本目录，执行下面的命令。更换机器时调整 MySQL、Tomcat 9 和 Maven 路径。独立 MySQL 运行目录保存随机生成的数据库凭据。

```powershell
pwsh -NoProfile -File ./scripts/Start-Local.ps1 -MysqlHome 'F:\mysql' -TomcatHome 'E:\emp-mis-lab2-runtime-20261112\apache-tomcat-9.0.123' -Maven 'F:\idea\IntelliJ IDEA 2025.3.3\plugins\maven\lib\maven3\bin\mvn.cmd' -RuntimeDir 'E:\course-cms-runtime-20261118'
```

启动后访问 http://127.0.0.1:18093/course-cms/ 。管理员用户名为 `cms_admin`，首次生成的密码保存在上述 RuntimeDir 的 `local-settings.json` 的 `admin` 字段。管理页面依赖角色权限，普通账号注册后默认为读者。管理员给不同测试账号分配编辑、审核员和发布员角色后，可以分别完成各环节。审核员不能审核自己提交的稿件。

健康检查为 GET http://127.0.0.1:18093/course-cms/api/status 。

MySQL 默认监听 127.0.0.1:13353，Tomcat 默认监听 127.0.0.1:18093。若使用自有 MySQL 8.0.16+，以管理账号执行 sql/init.sql，再为应用账号授予 course_cms 库上的 SELECT、INSERT、UPDATE、DELETE 权限。在 Tomcat 进程中设置 `CMS_DB_URL`、`CMS_DB_USER`、`CMS_DB_PASSWORD`，首次启动设置 `CMS_ADMIN_USER` 和 `CMS_ADMIN_PASSWORD`，然后把 `course-cms.war` 放到 Tomcat 的 webapps 目录。管理员密码至少 10 位。

## 分页示例

`GET /course-cms/api/demo/category-page?page=1&size=1` 使用 MyBatis-Plus 分页读取启用的根分类。默认页码为 1，默认每页 20 条。页码范围为 1 至 10000，每页条数范围为 1 至 100，越界或非数字输入返回 HTTP 400。列表按 `sort_order` 和 `id` 升序排列。课程项目分类树的编辑、移动、启停和删除仍需在业务模块实现。

## 验收与交付

- `docs/CMS接口.openapi.json` 收录 24 个操作，可导入 Apifox。先 POST `/api/session`，保留 JSESSIONID Cookie，将响应 `data.csrfToken` 加入受保护写请求的 `X-CSRF-Token` 头。
- `scripts/Test-Cms.ps1` 可在独立测试库重复运行。脚本建测试账号、分类与文章，以随机后缀避免冲突，默认下架最后一篇样例，传入 `-KeepPublished` 可保留展示。测试数据和日志保留在测试库，建议使用单独运行目录和端口。命令如下。

```powershell
pwsh -NoProfile -File ./scripts/Test-Cms.ps1 -Settings 'E:\course-cms-runtime-20261118\local-settings.json' -Report './docs/HTTP实测记录.json' -KeepPublished
```

- `docs/HTTP实测记录.json` 收录 63 项 HTTP 结果。浏览器实测截图位于 `docs/运行截图`。
- `docs/IDEA运行实测.md` 和 `docs/IDEA接口复测.json` 记录从 IDEA 启动后的 64 项回归。运行窗口截图见 `docs/运行截图/IDEA运行窗口.jpg`。
- `docs/Apifox联调实测.json` 记录桌面端 42 项实测，`docs/Apifox联调与复现.md` 说明操作方法。源码复核及证据见 `docs/源码复核记录.md`。
- `sql/performance.sql` 只使用当前会话的临时表，`docs/SQL执行计划.txt` 收录 MySQL 20 000 行对照结果。
- `企业级CMS课程设计结题报告.docx` 含需求、设计图、运行截图、测试与过程说明。AI 使用范围见 `docs/开发过程记录.md`。
- 本机交付包另附 `docs/AI交互与调试记录.txt`、`docs/版本与变更证据.txt` 和 `docs/本人复核填写表.txt`。
- 12 月 6 日项目复核通过 64 项 HTTP 回归。接口结果、分页 SQL 和索引计划保存在 `docs/复核接口实测.json`、`docs/复核分页SQL实测.txt` 和 `docs/复核SQL执行计划.txt`。
