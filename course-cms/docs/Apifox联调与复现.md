# Apifox 桌面端联调与复现

2026 年 11 月 20 日在 Apifox Desktop 2.8.50 的快捷请求中运行后置脚本，向本机 CMS 服务发出 42 条 HTTP 请求。Apifox 对 HTTP 状态、业务码及关键响应字段逐项检查，42 项全部通过，结果写出返回 HTTP 200。

| HTTP 状态 | 通过用例数 |
| --- | ---: |
| 200 | 33 |
| 401 | 2 |
| 403 | 2 |
| 404 | 1 |
| 409 | 4 |
| 合计 | 42 |

用例覆盖注册登录、角色赋予、多级分类、CSRF 拒绝、审核、陈旧版本、混合状态的批量发布回滚、搜索分页、下架后不可见及失败批次审计。完整断言见 `Apifox联调实测.json`，控制台截图位于 `运行截图/Apifox联调结果.jpg`。另外有 `CMS接口.openapi.json` 供接口导入。

## 本机复测

1. 在 IDEA 启动「CMS Tomcat 9」，确认 `http://127.0.0.1:18093/course-cms/api/status` 返回 200。
2. 在工程目录启动仅供本机使用的测试夹具。脚本后的第一个参数是本地管理员凭据文件，第二个参数是本次生成的结果文件。实际凭据保存在独立运行目录。

   ```powershell
   node ./scripts/Apifox-CmsFixture.cjs './.runtime/local-settings.json' './docs/Apifox联调实测.json'
   ```

3. 打开 Apifox 的未保存快捷请求，创建 GET `http://127.0.0.1:18103/suite`。在后置操作中添加脚本，粘贴 `scripts/Apifox-CmsPostprocess.js`。确保 Apifox 当前没有同一 CMS 的已登录会话。
4. 点击发送。脚本从 Apifox 顺序请求真实 CMS 接口，自动处理测试会话和写入令牌。控制台显示 `CMS Apifox 42/42 passed. Export HTTP 200`。请求结束后退出测试会话，测试发布的样例已下架。
5. 复测后关闭接收器。本地结果 JSON 仅收录方法、接口路径、预期与实际状态码和断言结论。
