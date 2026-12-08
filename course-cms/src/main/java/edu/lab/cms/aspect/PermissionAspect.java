package edu.lab.cms.aspect;

import static edu.lab.cms.common.CmsError.require;

import edu.lab.cms.service.Accounts;
import edu.lab.cms.web.SessionAccess;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

/**
 * 基于 Spring AOP 的接口级细粒度权限拦截切面。
 * 统一校验用户登录态、RBAC 权限码以及写请求的 CSRF 令牌，避免在控制器中重复编写鉴权逻辑。
 */
@Aspect
@Component
public class PermissionAspect {
    private final SessionAccess session;
    private final Accounts accounts;

    public PermissionAspect(SessionAccess session, Accounts accounts) {
        this.session = session;
        this.accounts = accounts;
    }

    /** 拦截所有标注 @RequiresPermission 的控制器方法并在执行前完成安全校验。 */
    @Before(value = "@annotation(rule)", argNames = "rule")
    public void authorize(RequiresPermission rule) {
        long id = session.user(); // 1. 校验登录会话（未登录返回 401）
        require(accounts.has(id, rule.value()), 403, "当前角色没有该操作权限"); // 2. 校验 RBAC 权限码
        if (rule.write()) {
            session.checkCsrf(); // 3. 写请求额外校验 X-CSRF-Token 防跨站伪造
        }
    }
}
